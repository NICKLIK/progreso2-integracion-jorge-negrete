package edu.udla.integracion.progreso2.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.udla.integracion.progreso2.model.CitaRequest;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CitaValidationService {

    private static final Path CSV_PATH = Paths.get("data/outbox/auditoria-citas.csv");
    private static final Path ERROR_LOG_PATH = Paths.get("data/errors/citas-rechazadas.log");

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void inicializarArchivos() throws IOException {
        Files.createDirectories(CSV_PATH.getParent());
        Files.createDirectories(ERROR_LOG_PATH.getParent());

        if (!Files.exists(CSV_PATH) || Files.size(CSV_PATH) == 0) {
            Files.writeString(
                    CSV_PATH,
                    "idCita,paciente,correo,especialidad,fechaCita,sede,valor\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
        }

        if (!Files.exists(ERROR_LOG_PATH)) {
            Files.createFile(ERROR_LOG_PATH);
        }
    }

    public List<String> validar(CitaRequest cita) {
        List<String> errores = new ArrayList<>();

        if (cita == null) {
            errores.add("El payload no puede estar vacío");
            return errores;
        }

        if (esVacio(cita.getIdCita())) {
            errores.add("idCita es obligatorio");
        }

        if (esVacio(cita.getPaciente())) {
            errores.add("paciente es obligatorio");
        }

        if (esVacio(cita.getCorreo())) {
            errores.add("correo es obligatorio");
        }

        if (esVacio(cita.getEspecialidad())) {
            errores.add("especialidad es obligatoria");
        }

        if (esVacio(cita.getFechaCita())) {
            errores.add("fechaCita es obligatoria");
        }

        if (esVacio(cita.getSede())) {
            errores.add("sede es obligatoria");
        }

        if (cita.getValor() == null || cita.getValor() <= 0) {
            errores.add("valor debe ser mayor a 0");
        }

        return errores;
    }

    public void registrarRechazo(CitaRequest cita, List<String> errores) {
        try {
            String idCita = obtenerIdCita(cita);
            String payload = cita != null ? objectMapper.writeValueAsString(cita) : "Payload nulo";

            String linea = String.format(
                    "[%s] idCita=%s | motivo=%s | payload=%s%n",
                    LocalDateTime.now(),
                    idCita,
                    String.join("; ", errores),
                    payload
            );

            Files.writeString(
                    ERROR_LOG_PATH,
                    linea,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );

        } catch (Exception e) {
            System.err.println("Error al registrar rechazo: " + e.getMessage());
        }
    }

    public void registrarErrorTecnico(CitaRequest cita, String motivo) {
        try {
            String idCita = obtenerIdCita(cita);
            String payload = cita != null ? objectMapper.writeValueAsString(cita) : "Payload nulo";

            String linea = String.format(
                    "[%s] idCita=%s | errorTecnico=%s | payload=%s%n",
                    LocalDateTime.now(),
                    idCita,
                    motivo,
                    payload
            );

            Files.writeString(
                    ERROR_LOG_PATH,
                    linea,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );

        } catch (Exception e) {
            System.err.println("Error al registrar error técnico: " + e.getMessage());
        }
    }

    private String obtenerIdCita(CitaRequest cita) {
        if (cita == null || esVacio(cita.getIdCita())) {
            return "SIN_ID";
        }

        return cita.getIdCita();
    }

    private boolean esVacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }
}