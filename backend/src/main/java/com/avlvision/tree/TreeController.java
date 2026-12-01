package com.avlvision.tree;

import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Multi-tree REST surface supporting AVL, BST, Red-Black, B-Tree, and B+ Tree formations. */
@RestController
@RequestMapping("/api/tree")
@CrossOrigin(origins = "*")
public class TreeController {

    private final TreeService service;

    public TreeController(TreeService service) {
        this.service = service;
    }

    public record ValueRequest(Integer value) {
    }

    public record ValuesRequest(List<Integer> values) {
    }

    public record InsertRequest(Integer value, List<Integer> values) {
    }

    @GetMapping("/catalog")
    public List<TreeDefinitionDto> catalog() {
        return service.catalog();
    }

    @PostMapping("/{type}/insert")
    public ResponseEntity<OperationResult> insert(
            @PathVariable String type,
            @RequestBody InsertRequest request
    ) {
        TreeType treeType = TreeType.fromParam(type);
        if (request.values() != null && !request.values().isEmpty()) {
            return ResponseEntity.ok(service.insertMany(treeType, request.values()));
        }
        if (request.value() == null) {
            return ResponseEntity.badRequest().body(new OperationResult(false,
                    "Provide an integer 'value' or a non-empty 'values' array.", List.of(), service.state(treeType)));
        }
        return ResponseEntity.ok(service.insert(treeType, request.value()));
    }

    @PostMapping("/{type}/delete")
    public ResponseEntity<OperationResult> delete(
            @PathVariable String type,
            @RequestBody ValueRequest request
    ) {
        TreeType treeType = TreeType.fromParam(type);
        if (request.value() == null) {
            return ResponseEntity.badRequest().body(new OperationResult(false,
                    "Provide an integer 'value'.", List.of(), service.state(treeType)));
        }
        return ResponseEntity.ok(service.delete(treeType, request.value()));
    }

    @PostMapping("/{type}/build")
    public ResponseEntity<OperationResult> build(
            @PathVariable String type,
            @RequestBody ValuesRequest request
    ) {
        TreeType treeType = TreeType.fromParam(type);
        if (request.values() == null || request.values().isEmpty()) {
            return ResponseEntity.badRequest().body(new OperationResult(false,
                    "Provide a non-empty 'values' array.", List.of(), service.state(treeType)));
        }
        return ResponseEntity.ok(service.build(treeType, request.values()));
    }

    @GetMapping("/{type}/state")
    public TreeStateDto state(@PathVariable String type) {
        return service.state(TreeType.fromParam(type));
    }

    @PostMapping("/{type}/reset")
    public OperationResult reset(@PathVariable String type) {
        return service.reset(TreeType.fromParam(type));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<OperationResult> handleUnsupportedType(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(new OperationResult(false, ex.getMessage(), List.of(), null));
    }
}
