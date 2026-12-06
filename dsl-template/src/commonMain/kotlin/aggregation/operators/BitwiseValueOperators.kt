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

import opensavvy.ktmongo.bson.BsonValueWriter
import opensavvy.ktmongo.dsl.BsonContext
import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.aggregation.AbstractValue
import opensavvy.ktmongo.dsl.aggregation.AggregationOperators
import opensavvy.ktmongo.dsl.aggregation.Value

/**
 * Bitwise operators for aggregation values.
 *
 * To learn more about aggregation operators, see [AggregationOperators].
 */
interface BitwiseValueOperators : ValueOperators {

	/**
	 * Performs a bitwise AND on the specified values.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Int,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set (Document::flags bitAnd 3)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitAnd/)
	 */
	@OptIn(LowLevelApi::class)
	infix fun <Context : Any> Value<Context, Int>.bitAnd(other: Value<Context, Int>): Value<Context, Int> =
		BitwiseNAryValueOperator(context, "bitAnd", listOf(this, other))

	/**
	 * Performs a bitwise AND on the specified values.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Long,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set (Document::flags bitAnd 3L)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitAnd/)
	 */
	@OptIn(LowLevelApi::class)
	@Suppress("INAPPLICABLE_JVM_NAME")
	@kotlin.jvm.JvmName("bitAndLong")
	infix fun <Context : Any> Value<Context, Long>.bitAnd(other: Value<Context, Long>): Value<Context, Long> =
		BitwiseNAryValueOperator(context, "bitAnd", listOf(this, other))

	/**
	 * Performs a bitwise NOT on the specified value.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Int,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set bitNot(Document::flags)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitNot/)
	 */
	@OptIn(LowLevelApi::class)
	fun <Context : Any> bitNot(value: Value<Context, Int>): Value<Context, Int> =
		BitwiseUnaryValueOperator(context, "bitNot", value)

	/**
	 * Performs a bitwise NOT on the specified value.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Long,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set bitNot(Document::flags)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitNot/)
	 */
	@OptIn(LowLevelApi::class)
	@Suppress("INAPPLICABLE_JVM_NAME")
	@kotlin.jvm.JvmName("bitNotLong")
	fun <Context : Any> bitNot(value: Value<Context, Long>): Value<Context, Long> =
		BitwiseUnaryValueOperator(context, "bitNot", value)

	/**
	 * Performs a bitwise OR on the specified values.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Int,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set (Document::flags bitOr 3)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitOr/)
	 */
	@OptIn(LowLevelApi::class)
	infix fun <Context : Any> Value<Context, Int>.bitOr(other: Value<Context, Int>): Value<Context, Int> =
		BitwiseNAryValueOperator(context, "bitOr", listOf(this, other))

	/**
	 * Performs a bitwise OR on the specified values.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Long,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set (Document::flags bitOr 3L)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitOr/)
	 */
	@OptIn(LowLevelApi::class)
	@Suppress("INAPPLICABLE_JVM_NAME")
	@kotlin.jvm.JvmName("bitOrLong")
	infix fun <Context : Any> Value<Context, Long>.bitOr(other: Value<Context, Long>): Value<Context, Long> =
		BitwiseNAryValueOperator(context, "bitOr", listOf(this, other))

	/**
	 * Performs a bitwise XOR on the specified values.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Int,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set (Document::flags bitXor 3)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitXor/)
	 */
	@OptIn(LowLevelApi::class)
	infix fun <Context : Any> Value<Context, Int>.bitXor(other: Value<Context, Int>): Value<Context, Int> =
		BitwiseNAryValueOperator(context, "bitXor", listOf(this, other))

	/**
	 * Performs a bitwise XOR on the specified values.
	 *
	 * ### Example
	 *
	 * ```kotlin
	 * class Document(
	 *     val flags: Long,
	 * )
	 *
	 * collection.aggregate()
	 *     .set {
	 *         Document::flags set (Document::flags bitXor 3L)
	 *     }.toList()
	 * ```
	 *
	 * ### External resources
	 *
	 * - [Official documentation](https://www.mongodb.com/docs/manual/reference/operator/aggregation/bitXor/)
	 */
	@OptIn(LowLevelApi::class)
	@Suppress("INAPPLICABLE_JVM_NAME")
	@kotlin.jvm.JvmName("bitXorLong")
	infix fun <Context : Any> Value<Context, Long>.bitXor(other: Value<Context, Long>): Value<Context, Long> =
		BitwiseNAryValueOperator(context, "bitXor", listOf(this, other))

	@LowLevelApi
	private class BitwiseNAryValueOperator<Context : Any, T>(
		context: BsonContext,
		private val operator: String,
		private val values: List<Value<Context, T>>,
	) : AbstractValue<Context, T>(context) {

		override fun simplify(): AbstractValue<Context, T> {
			val flattenedValues = ArrayList<Value<Context, T>>()

			for (value in values) {
				if (value is BitwiseNAryValueOperator && value.operator == operator) {
					flattenedValues += value.values
				} else {
					flattenedValues += value
				}
			}

			return if (flattenedValues != values) {
				BitwiseNAryValueOperator(context, operator, flattenedValues)
			} else {
				this
			}
		}

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				writeArray("\$$operator") {
					for (value in values) {
						value.writeTo(this)
					}
				}
			}
		}
	}

	@LowLevelApi
	private class BitwiseUnaryValueOperator<Context : Any, T>(
		context: BsonContext,
		private val operator: String,
		private val value: Value<Context, T>,
	) : AbstractValue<Context, T>(context) {

		override fun write(writer: BsonValueWriter) = with(writer) {
			writeDocument {
				write("\$$operator") {
					value.writeTo(this)
				}
			}
		}
	}
}
