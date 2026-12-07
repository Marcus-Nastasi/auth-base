package com.auth.core.shared;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.time.Clock;
import java.time.ZoneId;

public final class Constants {

    private Constants() {}

    public static final ZoneId ZONE_ID = ZoneId.of("America/Sao_Paulo");
    public static final Clock CLOCK = Clock.systemDefaultZone().withZone(ZONE_ID);

    // Email constants
    public static final String EMAIL_HOST_KEY = "mail.smtp.host";
    public static final String EMAIL_PORT_KEY = "mail.smtp.port";
    public static final String EMAIL_AUTH_KEY = "mail.smtp.auth";
    public static final String EMAIL_STARTTLS_KEY = "mail.smtp.starttls.enable";
    public static final String MIME_TYPE = "text/html; charset=UTF-8";

    // Object mapper
    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    static {
        OBJECT_MAPPER.registerModule(new JavaTimeModule())
            .enable(JsonGenerator.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(JsonGenerator.Feature.COMBINE_UNICODE_SURROGATES_IN_UTF8)
            .enable(JsonGenerator.Feature.IGNORE_UNKNOWN);
    }
}
