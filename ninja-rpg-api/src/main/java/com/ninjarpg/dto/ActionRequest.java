package com.ninjarpg.dto;
import jakarta.validation.constraints.*;
public record ActionRequest(@NotBlank String actorId, @NotNull Long jutsuId, String targetId, @NotNull Integer actionSeq) {}