package hospital.repository;

import hospital.model.Doctor;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class DoctorRepository extends JsonFileRepository<Doctor, Integer> {
    public DoctorRepository() { this(Path.of("data", "doctors.json")); }

    public DoctorRepository(Path filePath) {
        super(filePath, Doctor::getId, DoctorRepository::toMap, DoctorRepository::fromMap);
    }

    private static Map<String, Object> toMap(Doctor d) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", d.getId());
        map.put("name", d.getName());
        map.put("age", d.getAge());
        map.put("phone", d.getPhone());
        map.put("specialization", d.getSpecialization());
        map.put("roomNumber", d.getRoomNumber());
        return map;
    }

    private static Doctor fromMap(Map<String, String> row) {
        return new Doctor(
                Integer.parseInt(row.get("id")),
                row.get("name"),
                Integer.parseInt(row.get("age")),
                row.get("phone"),
                row.get("specialization"),
                row.get("roomNumber"));
    }
}
