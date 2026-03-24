package com.example.testfondos.testfondos.exception;

public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String resource) {
        super("Recurso no encontrado: " + resource);
    }
}
