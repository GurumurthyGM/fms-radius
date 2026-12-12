package com.ras.controller.web;

import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.stream.Collectors;

/** Turns validation errors of small inline forms into a single flash message. */
final class FlashErrors {

    private FlashErrors() {
    }

    static String summarize(BindingResult binding) {
        String fields = binding.getFieldErrors().stream()
                .map(FieldError::getField)
                .distinct()
                .map(field -> field + " " + binding.getFieldError(field).getDefaultMessage())
                .collect(Collectors.joining("; "));
        String global = binding.getGlobalErrors().stream()
                .map(e -> e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return "Please fix: " + (fields.isEmpty() ? global : global.isEmpty() ? fields : fields + "; " + global);
    }
}
