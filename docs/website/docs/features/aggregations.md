# Introduction to MongoDB aggregations in Kotlin

MongoDB aggregations are a way to declare a pipeline of operations that MongoDB will execute on your data. Unlike in regular queries, aggregation allow complex operators to better control your data. For example, you can compare two fields of the same document, sort based on a computed value, or combine multiple documents.

The aggregation framework is extensive, so not everything is currently supported by KtMongo. You can follow the progress in [#7](https://gitlab.com/opensavvy/ktmongo/-/issues/7). Don't hesitate to comment if you would want to prioritize a specific operator. We are also interested in real-world examples of your existing MongoDB aggregations.

In KtMongo, aggregations are written with a fluent builder, like `Iterable`, `Sequence`, `Flow` and `Stream`:

```kotlin
users.aggregate()
	.match { … }
	.sort { … }
	.limit(200)
	.toList()
```

Within each stage, you may combine values together.

!!! note ""
	Unlike other stages, [`match`](../api/dsl/opensavvy.ktmongo.dsl.aggregation.stages/-has-match/index.md#match) uses regular find syntax and not aggregation operators. Use the [`expr` operator](../api/dsl/opensavvy.ktmongo.dsl.query/-filter-query/index.md#expr) within `match` to access aggregation operators.

## Aggregation operators

Overall, most KtMongo operators can be used the same way in queries and aggregations, unlike in BSON where the syntax can vary massively.
Because Kotlin is a strongly-typed language, the compiler knows which variant of the operator is used, and the developer doesn't need to know the difference.

However, there are some differences between query and aggregation operators that you need to be careful about.

In a regular query, all operators called are automatically bound into the request:

```kotlin
users.find {
	User::name eq "Bob"
	User::age gte 18
}
```

This example generates:

```json
{
	"name": {
		"$eq": "Bob"
	},
	"age": {
		"$gte": 18
	}
}
```

However, aggregation operators behave like regular Kotlin code: only the last value in the lambda is returned.

```kotlin
users.find {
	expr {
		User::name eq "Bob"  // ⚠ Unused ⚠
		User::age gte 18
	}
}
```

In this example, the `$eq` isn't part of the request, and the compiler warns that it is unused.

As with any KtMongo object, you can add a `println(this)` just before the closing bracket of `find {}` to know exactly what request will be generated.

Because aggregation operators can accept more inputs than query operators, there may sometime be overload resolution ambiguities.
This is particularly frequent when using operators that accept vararg parameters.
In this situation, you can lift the ambiguity by using the [`of`](../api/dsl/opensavvy.ktmongo.dsl.aggregation.operators/-value-operators/index.md#of) operator.

<br/>

You can find the list of implemented aggregation operators [here](../api/dsl/opensavvy.ktmongo.dsl.aggregation/-aggregation-operators/index.md).

## Aggregation stages

You can find the list of implemented aggregation stages [here](../api/dsl/opensavvy.ktmongo.dsl.aggregation/-aggregation-pipeline/index.md).
