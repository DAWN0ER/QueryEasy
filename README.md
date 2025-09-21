# EASY QUERY - 优雅构造查询

## 前言

在作者使用ES的过程中，构造ES的查询 DSL 时最大的痛点，就是构造查询语句时缺少**编译时的字段名检查**和**字段类型检查**。

在作者调研目前现有的方案时，作者认为目前的方案有下列缺点：
- 使用字段名常量并不优雅，且缺少了字段类型检查。
- 类似 ORM 查询映射在 DOC 类型变更加字段的时候，也要联动变更，且查询映射并不灵活，一个字段可能对应多种查询条件，有点冗余。
- 部分类似 ORM 的查询会带来一个 DOC 类对应一个查询请求类，代码文件增长太多，有点臃肿。 
- 基本都没有**同时提供字段类型检查和字段名构造**的方案！

作者也希望能用一个更加优雅的方案，灵活地构造查询语句，不用额外构造映射类，通过现有的 DOC 类就能灵活构造查询条件，侵入性为零，且用的不是原生 ES 也能通过这个工具来构造查询。
在构造查询语句时，同时进行字段名检查和字段类型检查。

本项目只有两个代码类，轻量快捷，大家可以直接 copy 到自己项目中使用，0 改造成本，即开即用，性能优秀。

## 快速开始

以下面类为例：WebInfo 为 ES 索引结构
```java
@Data
public class WebInfo {

    // 主键ID
    private Long id;

    // 网站链接
    private String url;

    // 网站标题
    private String title;

    // 网站类型
    private Integer type;

    // 站长信息
    private User owner;
    
    // 负责人列表
    private List<User> staffs;
    
    // Tag 标签列表
    private List<Integer> tags;

    // 创建时间
    private Date createTime;

    // 更新时间
    private Date updateTime;
}
```
```java
@Data
public class User {

    private String name;

    private Long uid;
}
```

构造字段查询：
一级字段下的查询构造，十分简单，对现有的类0改造成本，且内设缓存提高反射性能（大约5倍性能）

```java
public class QueryMain {

    // 建议作为Bean的成员变量声明，内置线程安全缓存，长期使用可提升5倍性能。
    private static QueryFactory<WebInfo> factory = new QueryFactory<>();

    public static void main(String[] args) {
        // 一对一
        FieldQuery<String> fieldValue = factory.field(WebInfo::getUrl).value("blog.mydawn.space");
        // 一对多
        FieldQuery<List<Long>> termsQuery = factory.field(WebInfo::getId).values(Arrays.asList(1L, 2L, 3L));
        // 多对多
        FieldQuery<List<Integer>> tagsQuery = factory.field(WebInfo::getTags).value(Arrays.asList(1, 2, 3));
    }

}
```

构造多级字段查询：
```java
public class QueryMain {

    public static void main(String[] args) {
        QueryFactory<WebInfo> factory = new QueryFactory<>();
        /*
         path() 方用于处理类似：
         {
         "id":123,
         "owner":{
                "name":"dawn"
            }
         }
         */
        FieldQuery<String> query1 = factory.pathBuilder()
                .path(WebInfo::getOwner)
                // .path(User::getNextObj) 可长链嵌套
                .field(User::getName)
                .value("Dawn"); // // query1.field = owner.name
        /*
         pathList() 方用于处理类似：
         {
         "id":123,
         "staffs":[
                {
                    "name":"dawn"
                },
                {
                    "name":"error"
                }
            ]
         }
         */
        FieldQuery<Long> query2 = factory.pathBuilder()
                .pathList(WebInfo::getStaffs)
                .field(User::getUid)
                .value(1234L);
        // query2.field = staffs.uid
    }
}
```
支持通过缓存引用对象的类来提高性能：

```java
public class QueryMain {

    public static void main(String[] args) {
        QueryFactory<WebInfo> factory = new QueryFactory<>();
        QueryFactory<User> subFactory = new QueryFactory<>();
        FieldQuery<String> query1 = factory.pathBuilder()
                // 传入预设的 factory，提升性能大约 5-10 倍，链路越长性能提升越大
                .path(WebInfo::getOwner,subFactory)
                .field(User::getName)
                .value("Dawn");
        System.out.println(query1.getField());
        FieldQuery<Long> query2 = factory.pathBuilder()
                // 传入预设的 factory，提升性能大约 5-10 倍，链路越长性能提升越大
                .pathList(WebInfo::getStaffs, subFactory)
                .field(User::getUid)
                .value(1234L);
    }

}
```

