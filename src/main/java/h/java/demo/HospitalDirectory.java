package h.java.demo;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

public final class HospitalDirectory {
    private final List<String> hospitalUsernames;

    private HospitalDirectory(Collection<String> hospitalUsernames) {
        this.hospitalUsernames = hospitalUsernames.stream()
                .filter(Objects::nonNull)
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .filter(name -> !name.isEmpty())
                .distinct()
                .sorted()
                .toList();
        if (this.hospitalUsernames.isEmpty()) {
            throw new IllegalStateException("Configure at least one hospital name.");
        }
    }

    public static HospitalDirectory fromAccountsJson(String accountsJson, ObjectMapper objectMapper) {
        if (accountsJson == null || accountsJson.isBlank()) {
            throw new IllegalStateException("Configure HOSPITAL_ACCOUNTS_JSON with at least one hospital account before starting the application.");
        }
        try {
            Map<String, String> accounts = objectMapper.readValue(accountsJson, new TypeReference<>() {});
            if (accounts == null || accounts.isEmpty()) {
                throw new IllegalStateException("Configure at least one hospital account in HOSPITAL_ACCOUNTS_JSON.");
            }
            return new HospitalDirectory(accounts.keySet());
        } catch (JacksonException exception) {
            throw new IllegalStateException("HOSPITAL_ACCOUNTS_JSON must be a JSON object of hospital usernames and passwords.", exception);
        }
    }

    public static HospitalDirectory fromDemoUsernames(String configuredUsernames) {
        if (configuredUsernames == null || configuredUsernames.isBlank()) {
            throw new IllegalStateException("Configure at least one HOSPITAL_DEMO_USERNAMES entry for local-demo.");
        }
        return new HospitalDirectory(Arrays.asList(configuredUsernames.split(",")));
    }

    public List<String> hospitalUsernames() {
        return hospitalUsernames;
    }

    public boolean containsHospital(String username) {
        return username != null && hospitalUsernames.contains(username.trim().toLowerCase(Locale.ROOT));
    }
}
