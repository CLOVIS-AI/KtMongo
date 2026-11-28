/*
 * Copyright (c) 2026, OpenSavvy and contributors.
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

package opensavvy.ktmongo.dsl.aggregation.accumulators

import opensavvy.ktmongo.bson.BsonFieldWriter
import opensavvy.ktmongo.dsl.BsonContext
import opensavvy.ktmongo.dsl.DangerousMongoApi
import opensavvy.ktmongo.dsl.KtMongoDsl
import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.aggregation.AccumulationOperators
import opensavvy.ktmongo.dsl.aggregation.Value
import opensavvy.ktmongo.dsl.aggregation.stages.HasSort
import opensavvy.ktmongo.dsl.path.Field
import opensavvy.ktmongo.dsl.path.Path
import opensavvy.ktmongo.dsl.tree.AbstractBsonNode

/**
 * Accumulators that select one of the values of the group.
 *
 * To learn more about accumulation operators, see [AccumulationOperators].
 */
@KtMongoDsl
interface SelectionValueAccumulators<From : Any, Into : Any> : ValueAccumulators<From, Into> {

	// region $first

	/**
	 * Selects [value] in the first document of the group.
	 *
	 * This operator should only be used when the pipeline has a specific order, for example following the
	 * [`sort` stage][HasSort.sort].
	 *
	 * If the first document doesn't have the field, `null` is selected.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val _id: String,
	 *     val name: String,
	 *     val age: Int,
	 *     val cityName: String,
	 * )
	 *
	 * class YoungestByCity(
	 *     val _id: String, // City name
	 *     val name: String,
	 * )
	 *
	 * users.aggregate()
	 *     .sort { ascending(User::age) }
	 *     .group {
	 *         YoungestByCity::_id set User::cityName
	 *         YoungestByCity::name first User::name
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/first/)
	 *
	 * @see last Selects the value in the last document.
	 */
	@OptIn(DangerousMongoApi::class, LowLevelApi::class)
	@Suppress("INVISIBLE_REFERENCE")
	infix fun <V> Field<Into, @kotlin.internal.Exact V>.first(value: Value<From, V>) {
		accept(SelectionValueAccumulator(value, this.path, "first", context))
	}

	// endregion
	// region $last

	/**
	 * Selects [value] in the last document of the group.
	 *
	 * This operator should only be used when the pipeline has a specific order, for example following the
	 * [`sort` stage][HasSort.sort].
	 *
	 * If the last document doesn't have the field, `null` is selected.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val _id: String,
	 *     val name: String,
	 *     val age: Int,
	 *     val cityName: String,
	 * )
	 *
	 * class OldestByCity(
	 *     val _id: String, // City name
	 *     val name: String,
	 * )
	 *
	 * users.aggregate()
	 *     .sort { ascending(User::age) }
	 *     .group {
	 *         OldestByCity::_id set User::cityName
	 *         OldestByCity::name last User::name
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/last/)
	 *
	 * @see first Selects the value in the first document.
	 */
	@OptIn(DangerousMongoApi::class, LowLevelApi::class)
	@Suppress("INVISIBLE_REFERENCE")
	infix fun <V> Field<Into, @kotlin.internal.Exact V>.last(value: Value<From, V>) {
		accept(SelectionValueAccumulator(value, this.path, "last", context))
	}

	// endregion
	// region $max

	/**
	 * Selects the largest [value] of the group.
	 *
	 * Values of different types are compared in the [BSON comparison order](https://www.mongodb.com/docs/manual/reference/bson-type-comparison-order/).
	 * Documents in which [value] is `null` or missing are ignored; if it is in all of them, `null` is selected.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val _id: String,
	 *     val age: Int,
	 *     val cityName: String,
	 * )
	 *
	 * class OldestAgeByCity(
	 *     val _id: String, // City name
	 *     val age: Int,
	 * )
	 *
	 * users.aggregate()
	 *     .group {
	 *         OldestAgeByCity::_id set User::cityName
	 *         OldestAgeByCity::age max User::age
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/max/)
	 *
	 * @see min Selects the smallest value.
	 */
	@OptIn(DangerousMongoApi::class, LowLevelApi::class)
	@Suppress("INVISIBLE_REFERENCE")
	infix fun <V> Field<Into, @kotlin.internal.Exact V>.max(value: Value<From, V>) {
		accept(SelectionValueAccumulator(value, this.path, "max", context))
	}

	// endregion
	// region $min

	/**
	 * Selects the smallest [value] of the group.
	 *
	 * Values of different types are compared in the [BSON comparison order](https://www.mongodb.com/docs/manual/reference/bson-type-comparison-order/).
	 * Documents in which [value] is `null` or missing are ignored; if it is in all of them, `null` is selected.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val _id: String,
	 *     val age: Int,
	 *     val cityName: String,
	 * )
	 *
	 * class YoungestAgeByCity(
	 *     val _id: String, // City name
	 *     val age: Int,
	 * )
	 *
	 * users.aggregate()
	 *     .group {
	 *         YoungestAgeByCity::_id set User::cityName
	 *         YoungestAgeByCity::age min User::age
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/min/)
	 *
	 * @see max Selects the largest value.
	 */
	@OptIn(DangerousMongoApi::class, LowLevelApi::class)
	@Suppress("INVISIBLE_REFERENCE")
	infix fun <V> Field<Into, @kotlin.internal.Exact V>.min(value: Value<From, V>) {
		accept(SelectionValueAccumulator(value, this.path, "min", context))
	}

	// endregion

	@LowLevelApi
	private class SelectionValueAccumulator(
		val value: Value<*, *>,
		val into: Path,
		val operatorName: String,
		context: BsonContext,
	) : AbstractBsonNode(context) {

		override fun write(writer: BsonFieldWriter) = with(writer) {
			writeDocument(into.toString()) {
				write("$$operatorName") {
					value.writeTo(this)
				}
			}
		}
	}
}
