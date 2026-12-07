package com.ninjarpg.dto;
import jakarta.validation.constraints.*;
import java.util.List;
public record TeamRequest(@NotNull @Size(min=1,max=4) List<Long> playerCharacterIds) {}