import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InvertedIndexItem {
    private int fileId;
    private int weight; //权重计算，标题出现次数 * 10 + 正文出现次数
}