package com.example.tigregym.application.DTOs;

import java.time.LocalDate;
public record HistoricoDiaResponse(LocalDate data, long exerciciosConcluidos) {}
