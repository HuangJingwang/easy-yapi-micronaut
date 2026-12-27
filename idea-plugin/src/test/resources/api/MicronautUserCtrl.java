package com.itangcent.api;

import com.itangcent.model.UserInfo;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.QueryValue;

/**
 * Micronaut user APIs
 */
@Controller("/api/users")
public class MicronautUserCtrl {

    /**
     * Get user detail
     *
     * @param id    user id
     * @param token auth header
     * @param lang  locale query
     */
    @Get("/{id}")
    public UserInfo getUser(
            @PathVariable("id") Long id,
            @Header("X-Token") String token,
            @QueryValue("lang") String lang
    ) {
        return null;
    }

    /**
     * Create user
     *
     * @param userInfo payload
     */
    @Post(uri = "/create")
    public UserInfo createUser(@Body UserInfo userInfo) {
        return null;
    }

    /**
     * Non-endpoint helper method should not be exported
     */
    public String helperMethod() {
        return "helper";
    }
}
