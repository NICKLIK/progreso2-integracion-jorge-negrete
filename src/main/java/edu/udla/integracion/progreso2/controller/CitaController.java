package edu.udla.integracion.progreso2.controller;

import edu.udla.integracion.progreso2.model.CitaRequest;
import edu.udla.integracion.progreso2.service.CitaValidationService;
import org.apache.camel.ProducerTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/citas")
public class CitaController {

    private final ProducerTemplate producerTemplate;
    private final CitaValidationService validationService;

    public CitaController(ProducerTemplate producerTemplate, CitaValidationService validationService) {
        this.producerTemplate = producerTemplate;
        this.validationService = validationService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> registrarCita(@RequestBody CitaRequest cita) {
        Map<String, Object> respuesta = new LinkedHashMap<>();

        List<String> errores = validationService.validar(cita);

        if (!errores.isEmpty()) {
            validationService.registrarRechazo(cita, errores);

            respuesta.put("estado", "RECHAZADA");
            respuesta.put("mensaje", "La solicitud de cita contiene datos inválidos");
            respuesta.put("errores", errores);

            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
        }

        try {
            producerTemplate.sendBody("direct:procesarCita", cita);

            respuesta.put("estado", "ACEPTADA");
            respuesta.put("mensaje", "Cita registrada e integración iniciada correctamente");
            respuesta.put("idCita", cita.getIdCita());

            return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);

        } catch (Exception e) {
            validationService.registrarErrorTecnico(cita, e.getMessage());

            respuesta.put("estado", "ERROR");
            respuesta.put("mensaje", "Ocurrió un error al procesar la integración");
            respuesta.put("detalle", e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(respuesta);
        }
    }
}