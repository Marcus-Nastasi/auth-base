package com.auth.core.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

import java.io.Serializable;
import java.util.Collection;

@Builder
@JsonInclude
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record PageResponse<T>(
        int page,
        int size,
        int nextPage,
        String nextPageLink,
        Collection<T> data
) implements Serializable {}
