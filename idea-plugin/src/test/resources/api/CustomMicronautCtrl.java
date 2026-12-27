package com.itangcent.api;

import com.itangcent.annotation.MyMicronautController;
import io.micronaut.http.annotation.Get;

/**
 * Meta-annotated Micronaut controller
 */
@MyMicronautController
public class CustomMicronautCtrl {

    /**
     * Health check
     */
    @Get("/health")
    public String health() {
        return "ok";
    }
}
