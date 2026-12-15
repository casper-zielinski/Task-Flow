package com.taskflow.taskflow.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
}
