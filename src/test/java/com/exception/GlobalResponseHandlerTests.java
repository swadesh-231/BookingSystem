package com.exception;

import com.config.ClockConfig;
import com.controller.SampleController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SampleController.class)
@Import({ClockConfig.class, SampleController.class})
@WithMockUser
class GlobalResponseHandlerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void wrapsObjectInEnvelope() throws Exception {
        mockMvc.perform(get("/sample/object"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Taj"))
                .andExpect(jsonPath("$.data.data").doesNotExist())
                .andExpect(jsonPath("$.error").value(nullValue()))
                .andExpect(jsonPath("$.timeStamp").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T.*Z")));
    }

    @Test
    void wrapsListInEnvelope() throws Exception {
        mockMvc.perform(get("/sample/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[1].name").value("Oberoi"));
    }

    @Test
    void leavesNoContentResponseEmpty() throws Exception {
        mockMvc.perform(get("/sample/nothing"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }
}
