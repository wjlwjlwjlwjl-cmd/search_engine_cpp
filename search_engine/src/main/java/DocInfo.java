import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DocInfo {
    private String title;
    private String url;
    private String content;
}
