package com.data_privacy_lineage.kaiquef30.api;

import com.data_privacy_lineage.kaiquef30.api.dto.QueryRequest;
import com.data_privacy_lineage.kaiquef30.api.dto.QueryResponse;
import com.data_privacy_lineage.kaiquef30.common.annotations.Masked;
import com.data_privacy_lineage.kaiquef30.api.service.QueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/query")
@RequiredArgsConstructor
public class QueryController {

    private final QueryService service;

    @PostMapping
    @Masked(resourceUrn = "")
    public List<QueryResponse> query(@Valid @RequestBody QueryRequest req) {
        try {
            return service.sampleRows(req.getDatasetUrn(), req.getFilter());
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, e.getMessage());
        }
    }
}
