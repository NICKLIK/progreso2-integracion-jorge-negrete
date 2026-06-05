package edu.udla.integracion.progreso2.routes;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.udla.integracion.progreso2.model.CitaRequest;
import edu.udla.integracion.progreso2.service.CitaValidationService;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class CitaIntegrationRoute extends RouteBuilder {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CitaValidationService validationService;

    public CitaIntegrationRoute(CitaValidationService validationService) {
        this.validationService = validationService;
    }

    @Override
    public void configure() {

        onException(Exception.class)
                .handled(true)
                .process(exchange -> {
                    Exception exception = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
                    CitaRequest cita = exchange.getIn().getBody(CitaRequest.class);

                    String motivo = exception != null
                            ? exception.getMessage()
                            : "Error desconocido en ruta Camel";

                    validationService.registrarErrorTecnico(cita, motivo);
                })
                .log("Error controlado en integración: ${exception.message}");

        from("direct:procesarCita")
                .routeId("ruta-principal-cita")
                .log("Procesando cita válida: ${body}")
                .wireTap("direct:enviarFacturacion")
                .wireTap("direct:publicarEventoCita")
                .to("direct:generarArchivoAuditoria")
                .log("Flujo de integración finalizado correctamente.");

        from("direct:enviarFacturacion")
                .routeId("ruta-point-to-point-facturacion")
                .process(exchange -> {
                    CitaRequest cita = exchange.getIn().getBody(CitaRequest.class);

                    Map<String, Object> comandoFacturacion = new LinkedHashMap<>();
                    comandoFacturacion.put("idCita", cita.getIdCita());
                    comandoFacturacion.put("paciente", cita.getPaciente());
                    comandoFacturacion.put("especialidad", cita.getEspecialidad());
                    comandoFacturacion.put("valor", cita.getValor());
                    comandoFacturacion.put("tipoMensaje", "COMANDO_FACTURAR_CITA");

                    exchange.getIn().setBody(objectMapper.writeValueAsString(comandoFacturacion));
                    exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "application/json");
                })
                .to("spring-rabbitmq:billing.exchange?routingKey=billing.created")
                .log("Mensaje enviado a billing.queue por Point-to-Point: ${body}");

        from("direct:publicarEventoCita")
                .routeId("ruta-publish-subscribe-evento-cita")
                .process(exchange -> {
                    CitaRequest cita = exchange.getIn().getBody(CitaRequest.class);

                    Map<String, Object> eventoCita = new LinkedHashMap<>();
                    eventoCita.put("idCita", cita.getIdCita());
                    eventoCita.put("paciente", cita.getPaciente());
                    eventoCita.put("correo", cita.getCorreo());
                    eventoCita.put("especialidad", cita.getEspecialidad());
                    eventoCita.put("fechaCita", cita.getFechaCita());
                    eventoCita.put("sede", cita.getSede());
                    eventoCita.put("tipoEvento", "CITA_CONFIRMADA");

                    exchange.getIn().setBody(objectMapper.writeValueAsString(eventoCita));
                    exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "application/json");
                })
                .to("spring-rabbitmq:appointments.events?exchangeType=fanout")
                .log("Evento publicado en appointments.events para notifications.queue y analytics.queue: ${body}");

        from("direct:generarArchivoAuditoria")
                .routeId("ruta-transferencia-archivo-csv")
                .process(exchange -> {
                    CitaRequest cita = exchange.getIn().getBody(CitaRequest.class);

                    String lineaCsv = String.format(
                            "%s,%s,%s,%s,%s,%s,%.2f%n",
                            limpiar(cita.getIdCita()),
                            limpiar(cita.getPaciente()),
                            limpiar(cita.getCorreo()),
                            limpiar(cita.getEspecialidad()),
                            limpiar(cita.getFechaCita()),
                            limpiar(cita.getSede()),
                            cita.getValor()
                    );

                    exchange.getIn().setBody(lineaCsv);
                })
                .to("file:data/outbox?fileName=auditoria-citas.csv&fileExist=Append")
                .log("Línea agregada al archivo CSV de auditoría.");

        from("timer:trazaInicio?repeatCount=1")
                .routeId("ruta-trazabilidad-inicio")
                .log("Aplicación de integración Salud360 iniciada correctamente: " + LocalDateTime.now());
    }

    private String limpiar(String valor) {
        if (valor == null) {
            return "";
        }

        return valor.replace(",", " ").trim();
    }
}