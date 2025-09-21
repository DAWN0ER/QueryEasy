/**
 * Created with IntelliJ IDEA.
 * Description:
 *
 * @author Dawn Yang
 * @since 2025/09/21/13:55
 */
public class FieldQuery<T> {

    private final String field;

    private final T value;

    public FieldQuery(String field, T value) {
        this.field = field;
        this.value = value;
    }

    public String getField() {
        return field;
    }

    public T getValue() {
        return value;
    }
}
