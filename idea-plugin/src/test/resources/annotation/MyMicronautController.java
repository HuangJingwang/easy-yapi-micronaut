package com.itangcent.annotation;

import io.micronaut.http.annotation.Controller;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
@Controller
public @interface MyMicronautController {
    String value() default "";
}
