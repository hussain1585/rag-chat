package com.hussi.rag.dto;

import jakarta.validation.constraints.NotNull;

public record FavoriteRequest(@NotNull(message = "isFavorite status must be provided") Boolean isFavorite) {
}