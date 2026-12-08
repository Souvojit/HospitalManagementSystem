package hospital.repository;

import hospital.model.Patient;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class PatientRepository extends JsonFileRepository<Patient, Integer> {
    public PatientRepository() { this(Path.of("data", "patients.json")); }

    public PatientRepository(Path filePath) {
        super(filePath, Patient::getId, PatientRepository::toMap, PatientRepository::fromMap);
    }

    private static Map<String, Object> toMap(Patient p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.getId());
        map.put("name", p.getName());
        map.put("age", p.getAge());
        map.put("phone", p.getPhone());
        map.put("ailment", p.getAilment());
        map.put("bloodGroup", p.getBloodGroup());
        return map;
    }

    private static Patient fromMap(Map<String, String> row) {
        return new Patient(
                Integer.parseInt(row.get("id")),
                row.get("name"),
                Integer.parseInt(row.get("age")),
                row.get("phone"),
                row.get("ailment"),
                row.get("bloodGroup"));
    }
}
