package eiu.officehours.application.dto.response;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LecturerResponse {
    private UUID id;
    private String slug;
    private String name;
    private String department;
    private String photoUrl;
    private String blurb;
}
