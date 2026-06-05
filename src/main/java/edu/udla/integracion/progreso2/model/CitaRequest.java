package edu.udla.integracion.progreso2.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CitaRequest {

    @NotBlank(message = "idCita es obligatorio")
    private String idCita;

    @NotBlank(message = "paciente es obligatorio")
    private String paciente;

    @NotBlank(message = "correo es obligatorio")
    private String correo;

    @NotBlank(message = "especialidad es obligatoria")
    private String especialidad;

    @NotBlank(message = "fechaCita es obligatoria")
    private String fechaCita;

    @NotBlank(message = "sede es obligatoria")
    private String sede;

    @NotNull(message = "valor es obligatorio")
    @DecimalMin(value = "0.01", message = "valor debe ser mayor a 0")
    private Double valor;

    public CitaRequest() {
    }

    public String getIdCita() {
        return idCita;
    }

    public void setIdCita(String idCita) {
        this.idCita = idCita;
    }

    public String getPaciente() {
        return paciente;
    }

    public void setPaciente(String paciente) {
        this.paciente = paciente;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(String especialidad) {
        this.especialidad = especialidad;
    }

    public String getFechaCita() {
        return fechaCita;
    }

    public void setFechaCita(String fechaCita) {
        this.fechaCita = fechaCita;
    }

    public String getSede() {
        return sede;
    }

    public void setSede(String sede) {
        this.sede = sede;
    }

    public Double getValor() {
        return valor;
    }

    public void setValor(Double valor) {
        this.valor = valor;
    }

    @Override
    public String toString() {
        return "CitaRequest{" +
                "idCita='" + idCita + '\'' +
                ", paciente='" + paciente + '\'' +
                ", correo='" + correo + '\'' +
                ", especialidad='" + especialidad + '\'' +
                ", fechaCita='" + fechaCita + '\'' +
                ", sede='" + sede + '\'' +
                ", valor=" + valor +
                '}';
    }
}