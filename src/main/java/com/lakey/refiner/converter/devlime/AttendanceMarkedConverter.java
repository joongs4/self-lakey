package com.lakey.refiner.converter.devlime;

import com.lakey.model.Profile;
import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.refiner.ConversionResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class AttendanceMarkedConverter extends AbstractDevLimeConverter {

    public AttendanceMarkedConverter() {
        super("AttendanceMarked");
    }

    @Override
    public ConversionResult convert(RawEvent e) {
        List<Timeline> timelines = new ArrayList<>();
        List<Profile> profiles = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        String memberId = req(e.payload(), "memberId", errors);
        String status = req(e.payload(), "attendanceStatus", errors);
        if (memberId != null && status != null) {
            timelines.add(timeline(
                    e,
                    "Member",
                    memberId,
                    "Attendance",
                    "근태 상태가 %s로 기록되었습니다.".formatted(status),
                    "Attendance",
                    opt(e.payload(), "attendanceRecordId")
            ));

            String effectiveDate = opt(e.payload(), "effectiveDate");
            Map<String, Object> content = Map.of(
                    "attendanceStatus", status,
                    "effectiveDate", nullToDash(effectiveDate)
            );
            profiles.add(profile(
                    e,
                    "pf_member_" + memberId,
                    "Member",
                    memberId,
                    "Attendance",
                    content
            ));
        }

        return ConversionResult.converted(timelines, profiles, errors);
    }
}
