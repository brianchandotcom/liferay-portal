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

The two argument `JSONUtil.toJSONArray` throws `Exception`. In a method that
does not declare it, pass a `Log` as the third argument instead:

```java
JSONArray jsonArray = JSONUtil.toJSONArray(
    users, user -> JSONUtil.put("name", user.getFullName()), _log);
```

---

Use `JSONUtil.toString`, when possible.

### Examples

```java
String value = JSONUtil.put(
	"city", "Los Angeles"
).put(
	"country", "United States"
).put(
	"place", "Los Angeles County Museum of Art"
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
		"place", "Los Angeles County Museum of Art"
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