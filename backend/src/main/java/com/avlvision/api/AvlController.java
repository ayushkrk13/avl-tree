package com.avlvision.api;

import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** REST surface consumed by the React frontend. */
@RestController
@RequestMapping("/api/avl")
@CrossOrigin(origins = "*")
public class AvlController {

    private final AvlService service;

    public AvlController(AvlService service) {
        this.service = service;
    }

    public record ValueRequest(Integer value) {
    }

    public record ValuesRequest(List<Integer> values) {
    }

    public record InsertRequest(Integer value, List<Integer> values) {
    }

    @PostMapping("/insert")
    public ResponseEntity<OperationResult> insert(@RequestBody InsertRequest request) {
        if (request.values() != null && !request.values().isEmpty()) {
            return ResponseEntity.ok(service.insertMany(request.values()));
        }
        if (request.value() == null) {
            return ResponseEntity.badRequest().body(new OperationResult(false,
                    "Provide an integer 'value' or a non-empty 'values' array.", List.of(), service.state()));
        }
        return ResponseEntity.ok(service.insert(request.value()));
    }

    @PostMapping("/delete")
    public ResponseEntity<OperationResult> delete(@RequestBody ValueRequest request) {
        if (request.value() == null) {
            return ResponseEntity.badRequest().body(new OperationResult(false,
                    "Provide an integer 'value'.", List.of(), service.state()));
        }
        return ResponseEntity.ok(service.delete(request.value()));
    }

    @PostMapping("/build")
    public ResponseEntity<OperationResult> build(@RequestBody ValuesRequest request) {
        if (request.values() == null || request.values().isEmpty()) {
            return ResponseEntity.badRequest().body(new OperationResult(false,
                    "Provide a non-empty 'values' array.", List.of(), service.state()));
        }
        return ResponseEntity.ok(service.build(request.values()));
    }

    @GetMapping("/state")
    public TreeStateDto state() {
        return service.state();
    }

    @PostMapping("/reset")
    public OperationResult reset() {
        return service.reset();
    }

    @GetMapping("/health")
    public String health() {
        return "AVL VISION engine is running";
    }
}
