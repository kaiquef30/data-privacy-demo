package com.data_privacy_lineage.kaiquef30.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc

class SecurityWebTest {

    @Autowired MockMvc mvc;

    private String basic(String user, String pass) {
        return "Basic " + Base64.getEncoder().encodeToString((user+":"+pass).getBytes());
    }


    @Test
    void apiRequiresAuth() throws Exception {
        mvc.perform(get("/api/catalog/datasets")).andExpect(status().isUnauthorized());
    }

    @Test
    void apiWithAuthPasses() throws Exception {
        mvc.perform(get("/api/catalog/datasets")
                        .header(HttpHeaders.AUTHORIZATION, basic("user","password")))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status != 200 && status != 204) {
                        throw new AssertionError("Expected 200 or 204 but got " + status);
                    }
                });
    }
}
