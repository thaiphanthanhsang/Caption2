package eiu.officehours.application.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeletedCountResponse {
    private int deletedCount;
}
