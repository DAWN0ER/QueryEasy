import java.io.Serializable;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created with IntelliJ IDEA.
 * Description: 以 DOC 类为粒度的查询构造器
 *
 * @author Dawn Yang
 * @since 2025/09/21/13:51
 */
public class QueryFactory<DOC> {

    private final Map<Class<?>, String> lambdaRefMap = new ConcurrentHashMap<>();

    public <V> FieldQueryBuilder<V> field(GetterRef<DOC, V> docFieldRef) {
        return new FieldQueryBuilder<>(getNameFromLambda(docFieldRef));
    }

    public FieldPathBuilder<DOC> pathBuilder(){
        return new FieldPathBuilder<>(this,new ArrayList<>());
    }

    private String getNameFromLambda(GetterRef<DOC, ?> docFieldRef) {
        return lambdaRefMap.computeIfAbsent(docFieldRef.getClass(), ref -> parseFieldName(docFieldRef));
    }

    private String parseFieldName(GetterRef<DOC, ?> docGetterRef) {
        try {
            Method writeReplace = docGetterRef.getClass().getDeclaredMethod("writeReplace");
            writeReplace.setAccessible(true);
            SerializedLambda lambda = (SerializedLambda) writeReplace.invoke(docGetterRef);
            return lambdaToFieldName(lambda.getImplMethodName());
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    private String lambdaToFieldName(String methodName) {
        if (methodName == null || !methodName.startsWith("get") || methodName.length() == 3) {
            throw new IllegalArgumentException(methodName + " 非 get 方法！");
        }
        String fieldName = methodName.substring(3);
        if (fieldName.length() == 1) {
            return fieldName.toLowerCase();
        }
        return Character.toLowerCase(fieldName.charAt(0)) + fieldName.substring(1);
    }

    public interface GetterRef<T, R> extends Serializable {
        R get(T target);
    }

    public static class FieldPathBuilder<SUB> {
        private final QueryFactory<SUB> factory;
        private final List<String> path;

        private FieldPathBuilder(QueryFactory<SUB> factory, List<String> path) {
            this.factory = factory;
            this.path = path;
        }

        public <V> FieldPathBuilder<V> path(GetterRef<SUB,V> docGetterRef, QueryFactory<V> sub) {
            path.add(this.factory.getNameFromLambda(docGetterRef));
            return new FieldPathBuilder<>(sub,path);
        }

        public <V> FieldPathBuilder<V> pathList(GetterRef<SUB,List<V>> docGetterRef, QueryFactory<V> sub) {
            path.add(this.factory.getNameFromLambda(docGetterRef));
            return new FieldPathBuilder<>(sub,path);
        }

        public <V> FieldPathBuilder<V> path(GetterRef<SUB,V> docGetterRef) {
            path.add(this.factory.getNameFromLambda(docGetterRef));
            return new FieldPathBuilder<>(new QueryFactory<>(),path);
        }

        public <V> FieldPathBuilder<V> pathList(GetterRef<SUB,List<V>> docGetterRef) {
            path.add(this.factory.getNameFromLambda(docGetterRef));
            return new FieldPathBuilder<>(new QueryFactory<>(),path);
        }

        public <FIELD> FieldQueryBuilder<FIELD> field(GetterRef<SUB, FIELD> docFieldRef) {
            String fieldName = this.factory.getNameFromLambda(docFieldRef);
            path.add(fieldName);
            return new FieldQueryBuilder<>(String.join(".",path));
        }
    }

    public static class FieldQueryBuilder<V> {
        private final String field;

        public FieldQueryBuilder(String path) {
            this.field = path;
        }

        public FieldQuery<V> value(V value) {
            return new FieldQuery<>(field,value);
        }

        public FieldQuery<List<V>> values(List<V> values) {
            return new FieldQuery<>(field,values);
        }
    }
}

