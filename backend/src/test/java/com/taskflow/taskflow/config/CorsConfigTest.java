package com.taskflow.taskflow.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.controller.queries.TaskQueryController;
import com.taskflow.taskflow.service.TaskQueryService;

/**
 * CORS preflight requests: the frontend origin is allowed for all API methods, other origins are rejected.
 */
@WebMvcTest(TaskQueryController.class)
@Import(CorsConfig.class)
@TestPropertySource(properties = "taskflow.cors.allowed-origins=http://localhost:3000")
class CorsConfigTest {

    private static final String FRONTEND_ORIGIN = "http://localhost:3000";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskQueryService service;

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST", "PUT", "DELETE"})
    void preflightFromFrontendOriginIsAllowed(String method) throws Exception {
        mockMvc.perform(options("/tasks")
                .header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND_ORIGIN));
    }

    @Test
    void preflightFromOtherOriginIsRejected() throws Exception {
        mockMvc.perform(options("/tasks")
                .header(HttpHeaders.ORIGIN, "http://evil.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    // Mutant: .exposedHeaders("X-Total-Count") removed -> the browser could not read the total count.
    @Test
    void responseExposesTotalCountHeaderToTheFrontend() throws Exception {
        Page<TaskResponse> empty = new PageImpl<>(java.util.List.of(), PageRequest.of(0, 50), 0);
        when(service.getTasks(any(), any(), any(), any(), anyInt(), anyInt())).thenReturn(empty);

        mockMvc.perform(get("/tasks").header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "X-Total-Count"));
    }
}
