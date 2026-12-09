package eiu.officehours.application.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;

import jakarta.validation.constraints.Size;

import lombok.Getter;

/** CẦN GIỮ: phân biệt thiếu meetingUrl với explicit null để không xóa link ngoài ý muốn. */
@Getter
public class BookingMeetingUrlRequest {
    @Size(max = 500)
    private String meetingUrl;

    @JsonIgnore private boolean meetingUrlPresent;

    @JsonSetter("meetingUrl")
    public void setMeetingUrl(String value) {
        meetingUrlPresent = true;
        meetingUrl = value;
    }
}
