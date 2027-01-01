## JSONUtilCheck

Use `JSONUtil.put` or `JSONUtil.putAll`, when possible.

### Examples

```java
JSONObject jsonObject = JSONUtil.put("Hello", "World");
```

Instead of

```java
JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

jsonObject.put("Hello", "World");
```

---

```java
JSONObject jsonObject = JSONUtil.put(
    "Hello", "World"
).put(
    "World", "Hello"
);
```

Instead of

```java
JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

jsonObject.put("Hello", "World");
jsonObject.put("World", "Hello");
```

---

```java
JSONArray jsonArray = JSONUtil.put(user);
```

Instead of

```java
JSONArray jsonArray = JSONFactoryUtil.createJSONArray();

jsonArray.put(user);
```

---

```java
JSONArray jsonArray = JSONUtil.putAll(user1, user2, user3, user4);
```

Instead of

```java
JSONArray jsonArray = JSONFactoryUtil.createJSONArray();

jsonArray.put(user1);
jsonArray.put(user2);
jsonArray.put(user3);
jsonArray.put(user4);
```

---

```java
JSONArray jsonArray = JSONUtil.putAll(user1, user2);
```

Instead of

```java
JSONArray jsonArray = JSONUtil.put(
    user1
).put(
    user2
);
```

---

```java
JSONObject jsonObject = JSONUtil.put(
    "key1", "value1"
).put(
    "key2", "value2"
);
```

Instead of

```java
JSONObject jsonObject = JSONUtil.put("key1", "value1");

jsonObject.put("key2", "value2");
```

The check only reports a `put` call in the statement right after the
declaration, so including it does not change when the other arguments are
evaluated.

---

Use `JSONUtil.toJSONArray`, when possible.

### Example

```java
JSONArray jsonArray = JSONUtil.toJSONArray(
    users, user -> JSONUtil.put("name", user.getFullName()));
```

Instead of

```java
JSONArray jsonArray = JSONFactoryUtil.createJSONArray();

for (User user : users) {
    jsonArray.put(JSONUtil.put("name", user.getFullName()));
}
```

`JSONUtil.toJSONArray` skips the elements for which the function returns
`null`, while `put` adds them, so check the values before replacing a loop
whose `put` can receive `null`.

The check only reports loops in a method that declares `throws Exception` or
in a lambda passed to a `put` method, where the two argument
`JSONUtil.toJSONArray` compiles.

---

Call `toString()` directly on `JSONUtil.put`, `JSONUtil.putAll`, or
`JSONUtil.toJSONArray` when the variable is only used to call `toString()`.

### Examples

```java
return JSONUtil.put("name", user.getFullName()).toString();
```

Instead of

```java
JSONObject jsonObject = JSONUtil.put("name", user.getFullName());

return jsonObject.toString();
```

---

```java
return JSONUtil.toJSONArray(
    users, user -> user.getFullName()
).toString();
```

Instead of

```java
JSONArray jsonArray = JSONUtil.toJSONArray(
    users, user -> user.getFullName());

return jsonArray.toString();
```

The check only reports a variable declaration whose next statement uses it
once, to call `toString()`, and does not use it afterwards.

---

Use `toString()` to convert a JSON object to a string, when possible.

### Examples

```java
String value = JSONUtil.put(
    "city", "Los Angeles"
).put(
    "country", "United States"
).put(
    "place", "Acme Museum"
).toString();
```

Instead of

```java
String value = String.valueOf(
    JSONUtil.put(
        "city", "Los Angeles"
    ).put(
        "country", "United States"
    ).put(
        "place", "Acme Museum"
    ));
```

---

```java
String value = jsonObject.toString();
```

Instead of

```java
String value = jsonObject.toJSONString();
```