package com.avlvision.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AvlControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void buildEndpointReturnsSnapshotsWithInsertionOrders() throws Exception {
        mockMvc.perform(post("/api/avl/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":[30,10,20]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.steps.length()").value(19))
                .andExpect(jsonPath("$.state.root.value").value(20))
                .andExpect(jsonPath("$.state.root.order").value(3))
                .andExpect(jsonPath("$.state.root.left.order").value(2))
                .andExpect(jsonPath("$.state.root.right.order").value(1))
                .andExpect(jsonPath("$.state.rotations").value(2));
    }

    @Test
    void insertDeleteStateAndResetEndpointsWorkTogether() throws Exception {
        mockMvc.perform(post("/api/avl/reset")).andExpect(status().isOk());

        mockMvc.perform(post("/api/avl/insert")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":21}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.root.value").value(21));

        mockMvc.perform(post("/api/avl/delete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":21}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.nodeCount").value(0));

        mockMvc.perform(get("/api/avl/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodeCount").value(0));

        mockMvc.perform(get("/api/avl/health"))
                .andExpect(status().isOk());
    }

    @Test
    void insertWithArrayAppendsToExistingTree() throws Exception {
        mockMvc.perform(post("/api/avl/reset")).andExpect(status().isOk());
        mockMvc.perform(post("/api/avl/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":[10]}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/avl/insert")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":[20,30]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Inserted 2 value(s)."))
                .andExpect(jsonPath("$.state.nodeCount").value(3))
                .andExpect(jsonPath("$.state.root.value").value(20));
    }

    @Test
    void invalidInsertRequestIsRejected() throws Exception {
        mockMvc.perform(post("/api/avl/insert")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}
