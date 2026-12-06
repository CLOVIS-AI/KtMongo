/*
 * Copyright (c) 2025-2026, OpenSavvy and contributors.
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

import opensavvy.ktmongo.bson.BsonFieldWriter
import opensavvy.ktmongo.bson.BsonValueWriter
import opensavvy.ktmongo.dsl.BsonContext
import opensavvy.ktmongo.dsl.DangerousMongoApi
import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.aggregation.AbstractValue
import opensavvy.ktmongo.dsl.aggregation.AggregationOperators
import opensavvy.ktmongo.dsl.aggregation.Value
import opensavvy.ktmongo.dsl.options.SortOptionDsl
import opensavvy.ktmongo.dsl.path.Field
import opensavvy.ktmongo.dsl.path.Path
import opensavvy.ktmongo.dsl.tree.AbstractBsonNode
import opensavvy.ktmongo.dsl.tree.AbstractCompoundBsonNode

/**
 * Operators to manipulate arrays.
 *
 * To learn more about aggregation operators, see [opensavvy.ktmongo.dsl.aggregation.AggregationOperators].
 */
interface ArrayValueOperators : ValueOperators {

	// region $avg

	/**
	 * Returns the average of the elements in the array.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 *     val averageScore: Double,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::averageScore set Player::scores.average()
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/avg/)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T : Number> Value<Context, Collection<Number?>>.average(): Value<Context, T> =
		AverageArrayValueOperator(
			input = this,
			context = context,
		)

	@LowLevelApi
	private class AverageArrayValueOperator<Context : Any, T>(
		private val input: Value<Context, Collection<*>>,
		context: BsonContext,
	) : AbstractValue<Context, T>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				write("\$avg") {
					input.writeTo(this)
				}
			}
		}
	}

	/**
	 * Returns the average of the elements in the array.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 *     val averageScore: Double,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::averageScore set Player::scores.average()
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/avg/)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T : Number> Iterable<Value<Context, Number?>>.average(): Value<Context, T> =
		AverageOfValueOperator(
			input = this.toList(),
			context = context,
		)

	/**
	 * Returns the average of the elements in the array.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 *     val averageScore: Double,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::averageScore set Player::scores.average()
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/avg/)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T : Number> average(vararg input: Value<Context, Number?>): Value<Context, T> =
		AverageOfValueOperator(
			input = input.asList(),
			context = context,
		)

	@Deprecated("Computing the average of 0 elements makes no sense, you should specify the elements to average as the receiver or as arguments.", level = DeprecationLevel.ERROR)
	fun <Context : Any, T : Number> average(): Value<Context, T> =
		error("Computing the average of 0 elements makes no sense, did you forget to specify arguments?")

	@LowLevelApi
	private class AverageOfValueOperator<Context : Any, T>(
		private val input: List<Value<Context, *>>,
		context: BsonContext,
	) : AbstractValue<Context, T>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeArray("\$avg") {
					for (document in input) {
						document.writeTo(this)
					}
				}
			}
		}
	}

	// endregion
	// region $filter

	/**
	 * Selects a subset of an array to return based on the specified [predicate], similarly to [Kotlin's `filter`][kotlin.collections.filter].
	 *
	 * The returned elements are in the original order.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Sensor(
	 *     val measurements: List<Int>,
	 * )
	 *
	 * collection.updateManyWithPipeline {
	 *     set {
	 *         Sensor::measurements set Sensor::measurements.filter { it gte 0 }
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/filter/)
	 *
	 * @param limit If set, specifies a maximum number of elements returned:
	 * only the first [limit] matching elements are returned, even if there are more matching elements.
	 * Must be greater or equal to `1`, or be `null`.
	 *
	 * @param variableName The name of the temporary variable passed to the [predicate] lambda, which represents the
	 * current element being iterated over. By default, `"this"`. Setting this parameter is only useful when using
	 * nested [filter] or other similar calls, which could otherwise conflict.
	 */
	@OptIn(LowLevelApi::class)
	@Suppress("INVISIBLE_REFERENCE")
	fun <Context : Any, T> Value<Context, Collection<T>>.filter(
		limit: Value<Context, Int>? = null,
		variableName: String = "this",
		predicate: AggregationOperators.(Value<Any, T>) -> Value<T & Any, Boolean>,
	): Value<Context, List<T>> =
		FilterValueOperator(
			input = this,
			predicate = PredicateEvaluator(context).predicate(ThisValue(variableName, context)),
			limit = limit,
			variableName = variableName,
			context = context,
		)

	@LowLevelApi
	private class PredicateEvaluator(override val context: BsonContext) : AggregationOperators

	@LowLevelApi
	private class ThisValue(
		private val variableName: String,
		context: BsonContext,
	) : AbstractValue<Any, Nothing>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeString("$$$variableName")
		}
	}

	@LowLevelApi
	private class FilterValueOperator<Context : Any, T>(
		private val input: Value<Context, Collection<T>>,
		private val predicate: Value<T & Any, Boolean>,
		private val variableName: String,
		private val limit: Value<Context, Number>?,
		context: BsonContext,
	) : AbstractValue<Context, List<T>>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeDocument("\$filter") {
					write("input") {
						input.writeTo(this)
					}

					writeString("as", variableName)

					write("cond") {
						predicate.writeTo(this)
					}

					if (limit != null) {
						write("limit") {
							limit.writeTo(this)
						}
					}
				}
			}
		}
	}

	// endregion
	// region $firstN

	/**
	 * Returns the first [limit] elements in an array, similar to [kotlin.collections.take].
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 *     val firstScores: List<Int>,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::firstScores set Player::scores.take(3)
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/firstN/#array-operator)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T> Value<Context, Collection<T>>.take(
		limit: Value<Context, Int>,
	): Value<Context, List<T>> =
		TakeValueOperator(
			input = this,
			limit = limit,
			context = context,
		)

	@LowLevelApi
	private class TakeValueOperator<Context : Any, T>(
		private val input: Value<Context, Collection<T>>,
		private val limit: Value<Context, Number>,
		context: BsonContext,
	) : AbstractValue<Context, List<T>>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeDocument("\$firstN") {
					write("input") {
						input.writeTo(this)
					}

					write("n") {
						limit.writeTo(this)
					}
				}
			}
		}
	}

	// endregion
	// region $lastN

	/**
	 * Returns the last [limit] elements in an array, similar to [kotlin.collections.takeLast].
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 *     val lastScores: List<Int>,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::lastScores set Player::scores.takeLast(3)
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/lastN/#array-operator)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T> Value<Context, Collection<T>>.takeLast(
		limit: Value<Context, Int>,
	): Value<Context, List<T>> =
		TakeLastValueOperator(
			input = this,
			limit = limit,
			context = context,
		)

	@LowLevelApi
	private class TakeLastValueOperator<Context : Any, T>(
		private val input: Value<Context, Collection<T>>,
		private val limit: Value<Context, Number>,
		context: BsonContext,
	) : AbstractValue<Context, List<T>>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeDocument("\$lastN") {
					write("input") {
						input.writeTo(this)
					}

					write("n") {
						limit.writeTo(this)
					}
				}
			}
		}
	}

	// endregion
	// region $map

	/**
	 * Applies a [transform] to all elements in an array and returns the array with the applied results, similar to
	 * [kotlin.collections.map].
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::scores set Player::scores
	 *             .map {
	 *                 it + 1
	 *             }
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/map/)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T, R> Value<Context, Collection<T>>.map(
		variableName: String = "this",
		transform: AggregationOperators.(Value<Any, T>) -> Value<Context, R>,
	): Value<Context, List<R>> =
		MapValueOperator(
			input = this,
			transform = PredicateEvaluator(context).transform(ThisValue(variableName, context)),
			variableName = variableName,
			context = context,
		)

	@LowLevelApi
	private class MapValueOperator<Context : Any, R>(
		private val input: Value<*, *>,
		private val transform: Value<*, *>,
		private val variableName: String,
		context: BsonContext,
	) : AbstractValue<Context, R>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeDocument("\$map") {
					write("input") {
						input.writeTo(this)
					}

					writeString("as", variableName)

					write("in") {
						transform.writeTo(this)
					}
				}
			}
		}
	}

	// endregion
	// region $sortArray

	/**
	 * Sorts an array based on its elements, in ascending order.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 *
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 *     val worstScores: List<Int>,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::bestScores set Player::scores
	 *             .sorted()
	 *             .take(5)
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/sortArray/)
	 *
	 * @see sortedBy Sort by fields of elements.
	 * @see sortedDescending Sort by elements in descending order.
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T> Value<Context, Collection<T>>.sorted(): Value<Context, List<T>> =
		SortValueOperator(
			input = this,
			sortOrder = SortSelfValueOperator(order = 1, context),
			context = context,
		)

	/**
	 * Sorts an array based on its elements, in descending order.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 *
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Int>,
	 *     val bestScores: List<Int>,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::bestScores set Player::scores
	 *             .sortedDescending()
	 *             .take(5)
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/sortArray/)
	 *
	 * @see sortedBy Sort by fields of elements.
	 * @see sortedDescending Sort by fields of elements.
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T> Value<Context, Collection<T>>.sortedDescending(): Value<Context, List<T>> =
		SortValueOperator(
			input = this,
			sortOrder = SortSelfValueOperator(order = -1, context),
			context = context,
		)

	/**
	 * Sorts an array based on fields of its elements.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Score(
	 *     val value: Int,
	 * )
	 *
	 * class Player(
	 *     val _id: ObjectId,
	 *     val scores: List<Score>,
	 *     val bestScores: List<Score>,
	 * )
	 *
	 * players.updateManyWithPipeline {
	 *     set {
	 *         Player::bestScores set Player::scores
	 *             .sortedBy { ascending(Score::value) }
	 *     }
	 * }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/sortArray/)
	 *
	 * @see sorted Sort by the elements themselves (ascending order).
	 * @see sortedDescending Sort by the elements themselves (descending order).
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any, T> Value<Context, Collection<T>>.sortedBy(
		order: SortOptionDsl<T & Any>.() -> Unit,
	): Value<Context, List<T>> =
		SortValueOperator(
			input = this,
			sortOrder = SortOptionDslBsonNode<T & Any>(context).apply { order() }.toValue(),
			context = context,
		)

	@LowLevelApi
	private class SortOptionDslBsonNode<Context : Any>(
		context: BsonContext,
	) : AbstractCompoundBsonNode(context), SortOptionDsl<Context> {

		@OptIn(DangerousMongoApi::class)
		override fun ascending(field: Field<Context, *>) {
			accept(SortBsonNode(field.path, 1, context))
		}

		@OptIn(DangerousMongoApi::class)
		override fun descending(field: Field<Context, *>) {
			accept(SortBsonNode(field.path, -1, context))
		}

		@LowLevelApi
		private class SortBsonNode(
			val path: Path,
			val value: Int,
			context: BsonContext,
		) : AbstractBsonNode(context) {

			override fun write(writer: BsonFieldWriter) = with(writer) {
				writeInt32(path.toString(), value)
			}
		}

		fun toValue(): Value<Context, Nothing> =
			SortOptionDslValue(context)

		@LowLevelApi
		private inner class SortOptionDslValue(
			context: BsonContext,
		) : AbstractValue<Context, Nothing>(context) {

			init {
				this@SortOptionDslBsonNode.freeze()
			}

			@LowLevelApi
			override fun write(writer: BsonValueWriter) = with(writer) {
				writeDocument {
					this@SortOptionDslBsonNode.writeTo(this)
				}
			}
		}
	}

	@LowLevelApi
	private class SortSelfValueOperator(
		private val order: Int,
		context: BsonContext,
	) : AbstractValue<Any, Nothing>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeInt32(order)
		}
	}

	@LowLevelApi
	private class SortValueOperator<Context : Any, T>(
		private val input: Value<Context, Collection<T>>,
		private val sortOrder: Value<T & Any, Nothing>,
		context: BsonContext,
	) : AbstractValue<Context, List<T>>(context) {

		init {
			sortOrder.freeze()
		}

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeDocument("\$sortArray") {
					write("input") {
						input.writeTo(this)
					}

					write("sortBy") {
						sortOrder.writeTo(this)
					}
				}
			}
		}
	}

	// endregion
	// region $allElementsTrue and $anyElementTrue

	/**
	 * Returns `true` if all elements of this array are true.
	 *
	 * An empty array returns `true`.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val enabledFeatures: List<Boolean>,
	 * )
	 *
	 * users.aggregate()
	 *     .project {
	 *         Field.unsafe<Boolean>("allFeaturesEnabled") set User::enabledFeatures.all()
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/allElementsTrue/)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any> Value<Context, Collection<Boolean>>.all(): Value<Context, Boolean> =
		BooleanArrayValueOperator(this, "\$allElementsTrue", context)

	/**
	 * Returns `true` if [predicate] returns `true` for every element of this array.
	 *
	 * An empty array returns `true`.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val scores: List<Int>,
	 * )
	 *
	 * players.aggregate()
	 *     .project {
	 *         Field.unsafe<Boolean>("allScoresPositive") set Player::scores.all { it gt 0 }
	 *     }
	 * ```
	 */
	fun <Context : Any, T> Value<Context, Collection<T>>.all(
		predicate: AggregationOperators.(Value<Any, T>) -> Value<T & Any, Boolean>,
	): Value<Context, Boolean> =
		this.mapPredicate(predicate).all()

	/**
	 * Returns `true` if any element of this array is true.
	 *
	 * An empty array returns `false`.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val enabledFeatures: List<Boolean>,
	 * )
	 *
	 * users.aggregate()
	 *     .project {
	 *         Field.unsafe<Boolean>("anyFeatureEnabled") set User::enabledFeatures.any()
	 *     }
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/anyElementTrue/)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any> Value<Context, Collection<Boolean>>.any(): Value<Context, Boolean> =
		BooleanArrayValueOperator(this, "\$anyElementTrue", context)

	/**
	 * Returns `true` if [predicate] returns `true` for any element of this array.
	 *
	 * An empty array returns `false`.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val scores: List<Int>,
	 * )
	 *
	 * players.aggregate()
	 *     .project {
	 *         Field.unsafe<Boolean>("hasPassingScore") set Player::scores.any { it gte 60 }
	 *     }
	 * ```
	 */
	fun <Context : Any, T> Value<Context, Collection<T>>.any(
		predicate: AggregationOperators.(Value<Any, T>) -> Value<T & Any, Boolean>,
	): Value<Context, Boolean> =
		this.mapPredicate(predicate).any()

	/**
	 * Returns `true` if no element of this array is true.
	 *
	 * An empty array returns `true`.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class User(
	 *     val enabledFeatures: List<Boolean>,
	 * )
	 *
	 * users.aggregate()
	 *     .project {
	 *         Field.unsafe<Boolean>("noFeatureEnabled") set User::enabledFeatures.none()
	 *     }
	 * ```
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any> Value<Context, Collection<Boolean>>.none(): Value<Context, Boolean> =
		BooleanArrayNoneValueOperator(this, context)

	/**
	 * Returns `true` if [predicate] returns `false` for every element of this array.
	 *
	 * An empty array returns `true`.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Player(
	 *     val scores: List<Int>,
	 * )
	 *
	 * players.aggregate()
	 *     .project {
	 *         Field.unsafe<Boolean>("noFailingScores") set Player::scores.none { it lt 0 }
	 *     }
	 * ```
	 */
	fun <Context : Any, T> Value<Context, Collection<T>>.none(
		predicate: AggregationOperators.(Value<Any, T>) -> Value<T & Any, Boolean>,
	): Value<Context, Boolean> =
		this.mapPredicate(predicate).none()

	@OptIn(LowLevelApi::class)
	private fun <Context : Any, T> Value<Context, Collection<T>>.mapPredicate(
		predicate: AggregationOperators.(Value<Any, T>) -> Value<T & Any, Boolean>,
	): Value<Context, List<Boolean>> =
		MapValueOperator(
			input = this,
			transform = PredicateEvaluator(context).predicate(ThisValue("this", context)),
			variableName = "this",
			context = context,
		)

	@LowLevelApi
	private class BooleanArrayValueOperator<Context : Any>(
		private val input: Value<Context, Collection<Boolean>>,
		private val operatorName: String,
		context: BsonContext,
	) : AbstractValue<Context, Boolean>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeArray(operatorName) {
					input.writeTo(this)
				}
			}
		}
	}

	@LowLevelApi
	private class BooleanArrayNoneValueOperator<Context : Any>(
		private val input: Value<Context, Collection<Boolean>>,
		context: BsonContext,
	) : AbstractValue<Context, Boolean>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeArray("\$not") {
					writeDocument {
						writeArray("\$anyElementTrue") {
							input.writeTo(this)
						}
					}
				}
			}
		}
	}

	// endregion
}
