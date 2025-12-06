
package com.data_privacy_lineage.kaiquef30.api.service;

import com.data_privacy_lineage.kaiquef30.api.dto.QueryResponse;
import com.data_privacy_lineage.kaiquef30.catalog.entity.ColumnMetadata;
import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;
import com.data_privacy_lineage.kaiquef30.catalog.repo.ColumnMetadataRepo;
import com.data_privacy_lineage.kaiquef30.catalog.repo.DatasetRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QueryService {

    private final DatasetRepo datasetRepo;
    private final ColumnMetadataRepo columnRepo;

    @Transactional(readOnly = true)
    public List<QueryResponse> sampleRows(String datasetUrn, String filter) {
        String[] parts = splitUrn(datasetUrn);
        String ns = parts[0];
        String name = parts[1];

        Optional<Dataset> ds = datasetRepo.findByNamespaceAndName(ns, name);
        if (ds.isEmpty()) {
            throw new NoSuchElementException("Dataset not found: " + datasetUrn);
        }

        List<ColumnMetadata> cols = columnRepo.findByDataset_NamespaceAndDataset_Name(ns, name);
        Map<String,String> samples = cols.stream()
                .collect(Collectors.toMap(
                        c -> c.getName().toLowerCase(),
                        c -> Optional.ofNullable(c.getSampleValue()).orElse(""),
                        (a,b) -> a
                ));

        List<QueryResponse> out = new ArrayList<>();
        for (int i=1;i<=10;i++) {
            String id = String.valueOf(i);
            String baseEmail = samples.getOrDefault("email", "user@example.com");
            String email = plusEmail(baseEmail, i);
            String phone = mutatePhone(samples.getOrDefault("phone", "+55 1199999-0000"), i);
            String nameVal = samples.getOrDefault("name", "Customer " + i);
            QueryResponse row = new QueryResponse(id, email, phone, nameVal);
            out.add(row);
        }

        if (filter != null && !filter.isBlank()) {
            String f = filter.toLowerCase();
            out = out.stream().filter(r ->
                    (r.getName()!=null && r.getName().toLowerCase().contains(f)) ||
                    (r.getEmail()!=null && r.getEmail().toLowerCase().contains(f))
            ).collect(Collectors.toList());
        }

        return out;
    }

    private static String[] splitUrn(String urn) {
        int pos = urn.lastIndexOf('.');
        if (pos <= 0 || pos >= urn.length()-1) {
            return new String[] {"", urn};
        }
        return new String[] { urn.substring(0,pos), urn.substring(pos+1) };
    }

    private static String plusEmail(String email, int i) {
        int at = email.indexOf('@');
        if (at <= 0) return email;
        String local = email.substring(0, at);
        String domain = email.substring(at);
        if (local.contains("+")) {
            local = local.substring(0, local.indexOf('+'));
        }
        return local + "+" + i + domain;
    }

    private static String mutatePhone(String phone, int i) {
        StringBuilder sb = new StringBuilder();
        int digits = 0;
        for (int idx = phone.length()-1; idx>=0; idx--) {
            char ch = phone.charAt(idx);
            if (Character.isDigit(ch) && digits < 4) {
                sb.append((char)('0' + (i % 10)));
                digits++;
            } else {
                sb.append(ch);
            }
        }
        return sb.reverse().toString();
    }
}
