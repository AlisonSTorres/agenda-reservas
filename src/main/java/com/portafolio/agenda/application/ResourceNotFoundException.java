package com.portafolio.agenda.application;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super("No se encontró " + resource + " con identificador " + id);
    }
}
