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

package opensavvy.ktmongo.dsl.aggregation

import opensavvy.ktmongo.dsl.KtMongoDsl
import opensavvy.ktmongo.dsl.aggregation.operators.*
import opensavvy.ktmongo.dsl.aggregation.stages.HasProject
import opensavvy.ktmongo.dsl.aggregation.stages.HasSet
import opensavvy.ktmongo.dsl.aggregation.stages.SetStageOperators
import opensavvy.ktmongo.dsl.path.Field
import opensavvy.ktmongo.dsl.query.FilterQuery

/**
 * DSL to instantiate aggregation values, available in most aggregation stages.
 *
 * ### What are aggregation values?
 *
 * In MongoDB, operators targeting regular queries and aggregation pipelines often have the same name but a different
 * syntax. Using KtMongo, operators keep the same name __and syntax__ for both usages, but the way they are used in
 * practice is still quite different. For example, compare [`$eq` (query)][FilterQuery.eq]
 * and [`$eq` (aggregation)][ComparisonValueOperators.eq].
 *
 * In regular queries, operators do not have a return type, and invoking them immediately adds them to the current query.
 * If multiple operators are called within the operation lambda, each of them is added to the query: operators "bind"
 * themselves on invoking. Operators always take a [field][Field] as first operand, and value as second operand. As an example:
 * ```kotlin
 * users.find {
 *     User::age gt 18
 *     User::scores[0] eq 10
 * }
 * ```
 * which generates:
 * ```json
 * { "$and": [{ "$eq": { "age": 18 } }, { "$eq": { "scores.0": 10 } }] }
 * ```
 *
 * In aggregations, operators have a return type and **only the last value of a block is taken into account**, just like
 * in regular Kotlin code. We can use regular variables to store parts of a more complex expression.
 * Operators accept multiple aggregation values which must conform to some type requirements. As an example:
 * ```kotlin
 * users.find {
 *     expr { // Use aggregation values in a regular find() request
 *         val maxScore = User::scores.max()
 *         maxScore lt 15
 *     }
 * }
 * ```
 * which generates:
 * ```json
 * { "expr": { "lt": [{ "$max": "$scores" }, { "$literal": 15 }] } }
 * ```
 *
 * Aggregation operators accept fields, property references, and raw Kotlin values directly. Use the [of][ValueOperators.of] operator
 * when encountering overload resolution errors, for example with operators that accept varargs.
 * Because each side of an operator accepts an aggregation value, we can thus compare multiple fields from the same document,
 * use conditionals or other complex requests.
 *
 * In this example, we used the [`$expr`][FilterQuery.expr] query predicate to write an aggregation value within
 * a regular query. `$expr` requires returning a boolean, so the last operator of the value needed to be a boolean-returning
 * operator, which `$lt` is one of. In other contexts, aggregation values can be typed with any other document type.
 *
 * When writing your first aggregation pipelines, keep in mind that **only the last value of each lambda is used**,
 * just like when calling Kotlin functions that return a value that is unused.
 *
 * ### Operators
 *
 * Access values:
 * - [`$literal`][ValueOperators.of]
 *
 * Conditionally compute values:
 * - [`$cond`][ConditionalValueOperators.cond]
 * - [`$switch`][ConditionalValueOperators.switch]
 *
 * Compare values:
 * - [`$eq`][ComparisonValueOperators.eq]
 * - [`$ne`][ComparisonValueOperators.ne]
 * - [`$gt`][ComparisonValueOperators.gt]
 * - [`$lt`][ComparisonValueOperators.lt]
 * - [`$gte`][ComparisonValueOperators.gte]
 * - [`$lte`][ComparisonValueOperators.lte]
 *
 * Arithmetic operators:
 * - [`$abs`][ArithmeticValueOperators.abs]
 * - [`$add`][ArithmeticValueOperators.plus]
 * - [`$ceil`][ArithmeticValueOperators.ceil]
 * - [`$divide`][ArithmeticValueOperators.div]
 * - [`$multiply`][ArithmeticValueOperators.times]
 * - [`$subtract`][ArithmeticValueOperators.minus]
 *
 * Bitwise operators:
 * - [`$bitAnd`][BitwiseValueOperators.bitAnd]
 * - [`$bitNot`][BitwiseValueOperators.bitNot]
 * - [`$bitOr`][BitwiseValueOperators.bitOr]
 * - [`$bitXor`][BitwiseValueOperators.bitXor]
 *
 * Array operators:
 * - [`$arrayElemAt`][ValueOperators.get]
 * - [`$allElementsTrue`][ArrayValueOperators.all]
 * - [`$avg`][ArrayValueOperators.average]
 * - [`$anyElementTrue`][ArrayValueOperators.any]
 * - [`$filter`][ArrayValueOperators.filter]
 * - [`$firstN`][ArrayValueOperators.take]
 * - [`$lastN`][ArrayValueOperators.takeLast]
 * - [`$map`][ArrayValueOperators.map]
 * - [`$sortArray`][ArrayValueOperators.sortedBy]
 *
 * Document operators:
 * - [`$getField`][ValueOperators.div]
 *
 * String operators:
 * - [`$concat`][StringValueOperators.concat]
 * - [`$ltrim`][StringValueOperators.trimStart]
 * - [`$replaceAll`][StringValueOperators.replace]
 * - [`$replaceOne`][StringValueOperators.replaceFirst]
 * - [`$rtrim`][StringValueOperators.trimEnd]
 * - [`$split`][StringValueOperators.split]
 * - [`$binarySize`][TypeValueOperators.binarySize]
 * - [`$strLenBytes`][StringValueOperators.lengthUTF8]
 * - [`$strLenCP`][StringValueOperators.length]
 * - [`$substrBytes`][StringValueOperators.substringUTF8]
 * - [`$substrCP`][StringValueOperators.substring]
 * - [`$toLower`][StringValueOperators.lowercase]
 * - [`$toUpper`][StringValueOperators.uppercase]
 * - [`$trim`][StringValueOperators.trim]
 *
 * Type operators:
 * - [`$type`][TypeValueOperators.type]
 * - [`$isArray`][TypeValueOperators.isArray]
 * - [`$isNumber`][TypeValueOperators.isNumber]
 * - [`$toBoolean`][TypeValueOperators.toBoolean]
 * - [`$toDate`][TypeValueOperators.toInstant]
 * - [`$toDouble`][TypeValueOperators.toDouble]
 * - [`$toInt`][TypeValueOperators.toInt]
 * - [`$toLong`][TypeValueOperators.toLong]
 * - [`$toObjectId`][TypeValueOperators.toObjectId]
 * - [`$toString`][TypeValueOperators.toText]
 * - [`$toUUID`][TypeValueOperators.toUuid]
 *
 * Date and time operators:
 * - [`$dayOfMonth`][DateTimeValueOperators.dayOfMonth]
 * - [`$dayOfWeek`][DateTimeValueOperators.dayOfWeekUS]
 * - [`$dayOfYear`][DateTimeValueOperators.dayOfYear]
 * - [`$hour`][DateTimeValueOperators.hour]
 * - [`$isoDayOfWeek`][DateTimeValueOperators.dayOfWeekISO]
 * - [`$isoWeek`][DateTimeValueOperators.weekISO]
 * - [`$isoWeekYear`][DateTimeValueOperators.yearOfISOWeek]
 * - [`$millisecond`][DateTimeValueOperators.millisecond]
 * - [`$minute`][DateTimeValueOperators.minute]
 * - [`$month`][DateTimeValueOperators.month]
 * - [`$second`][DateTimeValueOperators.second]
 * - [`$week`][DateTimeValueOperators.weekUS]
 * - [`$year`][DateTimeValueOperators.year]
 *
 * Trigonometric operators and angle management:
 * - [`$acos`][TrigonometryValueOperators.acos]
 * - [`$acosh`][TrigonometryValueOperators.acosh]
 * - [`$asin`][TrigonometryValueOperators.asin]
 * - [`$asinh`][TrigonometryValueOperators.asinh]
 * - [`$atan`][TrigonometryValueOperators.atan]
 * - [`$atan2`][TrigonometryValueOperators.atan2]
 * - [`$atanh`][TrigonometryValueOperators.atanh]
 * - [`$cos`][TrigonometryValueOperators.cos]
 * - [`$cosh`][TrigonometryValueOperators.cosh]
 * - [`$sin`][TrigonometryValueOperators.sin]
 * - [`$sinh`][TrigonometryValueOperators.sinh]
 * - [`$tan`][TrigonometryValueOperators.tan]
 * - [`$tanh`][TrigonometryValueOperators.tanh]
 * - [`$degreesToRadians`][TrigonometryValueOperators.toRadians]
 * - [`$radiansToDegrees`][TrigonometryValueOperators.toDegrees]
 *
 * Special variables:
 * - [`$$REMOVE`][SetStageOperators.Remove] (only available in [`$set`][HasSet.set] and [`$project`][HasProject.project])
 *
 * @see Value Representation of an aggregation value.
 */
@KtMongoDsl
interface AggregationOperators : ValueOperators,
	ArrayValueOperators,
	ComparisonValueOperators,
	ConditionalValueOperators,
	DateTimeValueOperators,
	ArithmeticValueOperators,
	BitwiseValueOperators,
	StringValueOperators,
	TrigonometryValueOperators,
	TypeValueOperators
