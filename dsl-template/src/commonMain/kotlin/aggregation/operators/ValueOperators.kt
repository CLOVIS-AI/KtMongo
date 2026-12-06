/*
 * Copyright (c) 2024-2026, OpenSavvy and contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package opensavvy.ktmongo.dsl.aggregation.operators

import opensavvy.ktmongo.bson.BsonArray
import opensavvy.ktmongo.bson.BsonDocument
import opensavvy.ktmongo.bson.BsonType
import opensavvy.ktmongo.bson.BsonValueWriter
import opensavvy.ktmongo.dsl.BsonContext
import opensavvy.ktmongo.dsl.KtMongoDsl
import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.aggregation.AbstractValue
import opensavvy.ktmongo.dsl.aggregation.AggregationOperators
import opensavvy.ktmongo.dsl.aggregation.Value
import opensavvy.ktmongo.dsl.path.*
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1
import kotlin.reflect.KType
import kotlin.reflect.typeOf

/**
 * Supertype for all interface operators describing operators on aggregation values.
 *
 * Most of the time, end-users will be using the subtype [AggregationOperators] instead of this interface.
 */
@KtMongoDsl
interface ValueOperators : FieldDsl {

	@LowLevelApi
	override val context: BsonContext

	/**
	 * Explicitly refers to a [field] as an [aggregation value][AggregationOperators].
	 *
	 * In most situations, the compiler can infer the aggregation value without needing an explicit `of` call.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Product(
	 *     val acceptanceDate: Instant,
	 *     val publishingDate: Instant,
	 * )
	 *
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         of(Product::publishingDate) lt of(Product::acceptanceDate)
	 *     }
	 * }
	 * ```
	 * This example can also be written with implicit `of` calls:
	 * ```kotlin
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         Product:publishingDate lt Product:acceptanceDate
	 *     }
	 * }
	 * ```
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, Result> of(field: Field<Context, Result>): Value<Context, Result> {
		// A Field can contain multiple kinds of paths
		// Some of them are supported within aggregations, some are not
		// Even the ones that are supported may require wrapping

		// The type parameters of this function are incorrect for all intermediate paths,
		// but since the type doesn't appear in the request itself, that doesn't matter.
		fun ofPath(path: Path): Value<Context, Result> {
			if (path.parent == null) {
				require(path.segment is PathSegment.Field) { "The field '$field' has a root of type ${path.segment::class}, which is not supported in aggregations" }
				return FieldValue(FieldImpl(path), context)
			}

			// The root case has been eliminated, let's focus on the recursion
			val parent = ofPath(path.parent)

			when (path.segment) {
				is PathSegment.Field if parent is FieldValue<*, *> && "." !in path.segment.name && !path.segment.name.startsWith("$") -> {
					// Case ….foo.bar <.baz>
					// We can join the new segment into the previous FieldValue
					return FieldValue(FieldImpl(parent.field.path / path.segment), context)
				}

				is PathSegment.Field -> {
					// Case (….foo × 5) <.bar>
					return GetFieldValue(
						root = parent,
						child = Path(path.segment.name),
						context = context,
					)
				}

				is PathSegment.Indexed -> {
					// Case (…foo) <[0]>
					return ArrayElemAtValue(
						array = parent,
						index = of(path.segment.index),
						context = context,
					)
				}

				PathSegment.AllPositional, PathSegment.Positional, is PathSegment.FilteredPositional ->
					throw IllegalArgumentException("The field '$field' contains the segment '${path.segment}', which is not supported in aggregations")
			}
		}

		return ofPath(field.path)
	}

	/**
	 * Explicitly refers to a [field] as an [aggregation value][AggregationOperators].
	 *
	 * In most situations, the compiler can infer the aggregation value without needing an explicit `of` call.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Product(
	 *     val acceptanceDate: Instant,
	 *     val publishingDate: Instant,
	 * )
	 *
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         of(Product::publishingDate) lt of(Product::acceptanceDate)
	 *     }
	 * }
	 * ```
	 * This example can also be written with implicit `of` calls:
	 * ```kotlin
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         Product:publishingDate lt Product:acceptanceDate
	 *     }
	 * }
	 * ```
	 */
	fun <Context : Any, Result> of(field: KProperty1<Context, Result>): Value<Context, Result> =
		of(field.field)

	/**
	 * Explicitly refers to a Kotlin [value] as an [aggregation value][AggregationOperators].
	 *
	 * In most situations, the compiler can infer the aggregation value without needing an explicit `of` call.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Product(
	 *     val age: Int,
	 * )
	 *
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         of(Product::age) lt of(15)
	 *     }
	 * }
	 * ```
	 * This example can also be written with implicit `of` calls:
	 * ```kotlin
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         Product:age lt 15
	 *     }
	 * }
	 * ```
	 */
	@OptIn(LowLevelApi::class)
	fun <Result> of(value: Result, type: KType): Value<Any, Result> =
		LiteralValue(value, context, type)

	/**
	 * Explicitly refers to a Kotlin [value] as an [aggregation value][AggregationOperators].
	 *
	 * In most situations, the compiler can infer the aggregation value without needing an explicit `of` call.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Product(
	 *     val age: Int,
	 * )
	 *
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         of(Product::age) lt of(15)
	 *     }
	 * }
	 * ```
	 * This example can also be written with implicit `of` calls:
	 * ```kotlin
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         Product:age lt 15
	 *     }
	 * }
	 * ```
	 */
	@Suppress("WRONG_MODIFIER_CONTAINING_DECLARATION")
	final inline fun <reified Result> of(value: Result): Value<Any, Result> =
		of(value, typeOf<Result>())

	/**
	 * Refers to a [BsonType] within an [aggregation value][AggregationOperators].
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Product(
	 *     val age: Int,
	 * )
	 *
	 * val publishedBeforeAcceptance = products.find {
	 *     expr {
	 *         of(Product::age).type eq of(BsonType.Int32)
	 *     }
	 * }
	 * ```
	 */
	@OptIn(LowLevelApi::class)
	fun of(value: BsonType): Value<Any, BsonType> =
		BsonTypeValue(value, context)

	/**
	 * Overwrites the represented type of this value.
	 *
	 * This method can be useful to bypass type checks.
	 *
	 * ### Example
	 *
	 * If a field has changed type over time, the DTO will use the newer type.
	 * However, you may still want to write a query using the old type:
	 *
	 * ```kotlin
	 * class User(
	 *     val _id: ObjectId,
	 *     val name: String,
	 *     val age: Int,
	 * )
	 *
	 * users.filter { User::age hasType BsonType.Double }
	 *     .updateManyWithPipeline {
	 *         set {
	 *             User::age set User::age.unsafeCast<Double>() // Reflect the old type
	 *                .toInt() // Convert to the new type
	 *         }
	 *     }
	 * ```
	 */
	fun <Context : Any, NewType> Any?.unsafeCast(): Value<Context, NewType> =
		of(this).unsafeCast()

	/**
	 * Refers to [field] as a nested field of the current value.
	 *
	 * ### Examples
	 *
	 * ```kotlin
	 * class User(
	 *     val name: String,
	 * )
	 *
	 * class Data(
	 *     val users: List<User>,
	 *     val userNames: List<Int>,
	 * )
	 *
	 * data.aggregate()
	 *     .set {
	 *         Data::userNames set Data::users.map { it / User::name }
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/getField/)
	 */
	@OptIn(LowLevelApi::class)
	operator fun <Context : Any, Root, Child> Value<Context, Root>.div(field: Field<Root, Child>): Value<Context, Child> =
		GetFieldValue(this, field.path, context)

	/**
	 * Refers to [field] as a nested field of the current value.
	 *
	 * ### Examples
	 *
	 * ```kotlin
	 * class User(
	 *     val name: String,
	 * )
	 *
	 * class Data(
	 *     val users: List<User>,
	 *     val userNames: List<Int>,
	 * )
	 *
	 * data.aggregate()
	 *     .set {
	 *         Data::userNames set Data::users.map { it / User::name }
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/getField/)
	 */
	operator fun <Context : Any, Root, Child> Value<Context, Root>.div(field: KProperty1<Root, Child>): Value<Context, Child> =
		this / field.field

	/**
	 * Refers to a child field of a field of type [BsonDocument].
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val _id: ObjectId,
	 *     val name: String,
	 *     val externalData: BsonDocument,
	 * )
	 *
	 * users.find {
	 *     User::externalData.get<Profile?>("profile") ne null
	 * }
	 * ```
	 */
	@OptIn(LowLevelApi::class)
	@Suppress("WRONG_MODIFIER_CONTAINING_DECLARATION")
	@JvmName("bsonField")
	final operator fun <Context : Any, Child> Value<Context, BsonDocument>.get(field: String): Value<Context, Child> =
		GetFieldValue(
			root = this,
			child = Path(field),
			context = context,
		)

	/**
	 * Refers to a child field of a field of type [BsonDocument].
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val _id: ObjectId,
	 *     val name: String,
	 *     val externalData: BsonDocument,
	 * )
	 *
	 * users.find {
	 *     User::externalData.get<Profile?>("profile") ne null
	 * }
	 * ```
	 */
	@OptIn(LowLevelApi::class)
	@Suppress("WRONG_MODIFIER_CONTAINING_DECLARATION")
	@JvmName("bsonItem")
	final operator fun <Context : Any, Child> Value<Context, BsonArray>.get(index: Int): Value<Context, Child> =
		ArrayElemAtValue(
			array = this,
			index = of(index),
			context = context,
		)

	/**
	 * Refers to a specific item in an array, by its index.
	 *
	 * ### Examples
	 *
	 * ```kotlin
	 * class Pet(
	 *     val name: String,
	 *     val age: Int,
	 * )
	 *
	 * class User(
	 *     val pets: List<Pet>,
	 *     val favorite: Pet,
	 * )
	 *
	 * users.aggregate()
	 *     .set {
	 *         User::favorite set User::pets[0] / Pet::name
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/arrayElemAt/)
	 */
	@OptIn(LowLevelApi::class)
	operator fun <Context : Any, Result> Value<Context, Collection<Result>>.get(index: Value<Context, Int>): Value<Context, Result> =
		ArrayElemAtValue(this, index, context)

	/**
	 * Refers to a specific item in an array, by its index.
	 *
	 * ### Examples
	 *
	 * ```kotlin
	 * class Pet(
	 *     val name: String,
	 *     val age: Int,
	 * )
	 *
	 * class User(
	 *     val pets: List<Pet>,
	 *     val favorite: Pet,
	 * )
	 *
	 * users.aggregate()
	 *     .set {
	 *         User::favorite set User::pets[0] / Pet::name
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/arrayElemAt/)
	 */
	operator fun <Context : Any, Result> Value<Context, Collection<Result>>.get(index: Field<Context, Int>): Value<Context, Result> =
		this[of(index)]

	/**
	 * Refers to a specific item in an array, by its index.
	 *
	 * ### Examples
	 *
	 * ```kotlin
	 * class Pet(
	 *     val name: String,
	 *     val age: Int,
	 * )
	 *
	 * class User(
	 *     val pets: List<Pet>,
	 *     val favorite: Pet,
	 * )
	 *
	 * users.aggregate()
	 *     .set {
	 *         User::favorite set User::pets[0] / Pet::name
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/arrayElemAt/)
	 */
	operator fun <Context : Any, Result> Value<Context, Collection<Result>>.get(index: KProperty1<Context, Int>): Value<Context, Result> =
		this[of(index)]

	/**
	 * Refers to a specific item in an array, by its index.
	 *
	 * ### Examples
	 *
	 * ```kotlin
	 * class Pet(
	 *     val name: String,
	 *     val age: Int,
	 * )
	 *
	 * class User(
	 *     val pets: List<Pet>,
	 *     val favorite: Pet,
	 * )
	 *
	 * users.aggregate()
	 *     .set {
	 *         User::favorite set User::pets[0] / Pet::name
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/arrayElemAt/)
	 */
	operator fun <Context : Any, Result> Value<Context, Collection<Result>>.get(index: Int): Value<Context, Result> =
		this[of(index)]

}

@OptIn(LowLevelApi::class)
private class FieldValue<Context : Any, Result>(
	val field: Field<Context, Result>,
	context: BsonContext,
) : AbstractValue<Context, Result>(context) {

	@LowLevelApi
	override fun write(writer: BsonValueWriter) {
		writer.writeString("$$field")
	}
}

@OptIn(LowLevelApi::class)
private class LiteralValue<Result>(
	val value: Any?,
	context: BsonContext,
	val type: KType,
) : AbstractValue<Any, Result>(context) {

	@LowLevelApi
	override fun write(writer: BsonValueWriter) {
		writer.writeDocument {
			writeSafe("\$literal", value, type)
		}
	}
}

@OptIn(LowLevelApi::class)
private class BsonTypeValue(
	val type: BsonType,
	context: BsonContext,
) : AbstractValue<Any, BsonType>(context) {

	@LowLevelApi
	override fun write(writer: BsonValueWriter) {
		writer.writeDocument {
			writeInt32("\$literal", type.code)
		}
	}
}

@OptIn(LowLevelApi::class)
private class GetFieldValue<Context : Any, Result>(
	private val root: Value<Context, *>,
	private val child: Path,
	context: BsonContext,
) : AbstractValue<Context, Result>(context) {

	@LowLevelApi
	override fun write(writer: BsonValueWriter) = with(writer) {
		writeDocument {
			writeDocument("\$getField") {
				write("input") {
					root.writeTo(this)
				}

				writeString("field", child.toString())
			}
		}
	}
}

@OptIn(LowLevelApi::class)
private class ArrayElemAtValue<Context : Any, Result>(
	private val array: Value<Context, *>,
	private val index: Value<Context, Int>,
	context: BsonContext,
) : AbstractValue<Context, Result>(context) {

	@LowLevelApi
	override fun write(writer: BsonValueWriter) = with(writer) {
		writeDocument {
			writeArray("\$arrayElemAt") {
				array.writeTo(this)
				index.writeTo(this)
			}
		}
	}
}
