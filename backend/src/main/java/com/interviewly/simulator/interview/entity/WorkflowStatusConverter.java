package com.interviewly.simulator.interview.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Locale;

@Converter
public class WorkflowStatusConverter implements AttributeConverter<WorkflowStatus, String> {

    @Override
    public String convertToDatabaseColumn(WorkflowStatus status) {
        return status == null ? null : status.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public WorkflowStatus convertToEntityAttribute(String status) {
        return status == null
                ? null
                : WorkflowStatus.valueOf(status.toUpperCase(Locale.ROOT));
    }
}
