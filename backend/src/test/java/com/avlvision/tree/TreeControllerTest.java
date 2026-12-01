package com.avlvision.tree;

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
class TreeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void catalogListsAllFiveTreeTypesWithDefinitionsAndExamples() throws Exception {
        mockMvc.perform(get("/api/tree/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].id").value("AVL"))
                .andExpect(jsonPath("$[1].id").value("BST"))
                .andExpect(jsonPath("$[2].id").value("RED_BLACK"))
                .andExpect(jsonPath("$[3].id").value("B_TREE"))
                .andExpect(jsonPath("$[4].id").value("B_PLUS"))
                .andExpect(jsonPath("$[3].examples.length()").value(4))
                .andExpect(jsonPath("$[4].examples.length()").value(4));
    }

    @Test
    void multiTreeEndpointsWorkForBstRedBlackBAndBPlus() throws Exception {
        mockMvc.perform(post("/api/tree/BST/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":[10,20,30]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.treeType").value("BST"))
                .andExpect(jsonPath("$.state.height").value(3));

        mockMvc.perform(post("/api/tree/RED_BLACK/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":[10,20,30]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.treeType").value("RED_BLACK"))
                .andExpect(jsonPath("$.state.root.color").value("BLACK"));

        mockMvc.perform(post("/api/tree/B_TREE/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":[10,20,30]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.treeType").value("B_TREE"))
                .andExpect(jsonPath("$.state.root.keys[0]").value(20))
                .andExpect(jsonPath("$.state.root.children.length()").value(2));

        mockMvc.perform(post("/api/tree/B_PLUS/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"values\":[10,20,30]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.treeType").value("B_PLUS"))
                .andExpect(jsonPath("$.state.root.keys[0]").value(20))
                .andExpect(jsonPath("$.state.root.children[1].keys[0]").value(20));
    }

    @Test
    void unsupportedTreeTypeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/tree/UNKNOWN/state"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}
