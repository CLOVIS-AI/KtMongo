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

package opensavvy.ktmongo.tests.api.operations

import kotlinx.serialization.Serializable
import opensavvy.ktmongo.api.MongoAggregationPipeline
import opensavvy.ktmongo.api.MongoClient
import opensavvy.ktmongo.api.first
import opensavvy.ktmongo.api.toList
import opensavvy.ktmongo.bson.types.ObjectId
import opensavvy.ktmongo.tests.api.collection
import opensavvy.prepared.suite.Prepared
import opensavvy.prepared.suite.SuiteDsl
import opensavvy.prepared.suite.assertions.matches

@Serializable
data class AggregationOperationsUser(
	val _id: ObjectId,
	val name: String,
	val age: Int,
)

@Serializable
data class AggregationArrayOperatorsUser(
	val _id: ObjectId,
	val booleans: List<Boolean>,
	val values: List<Int>,
)

@Serializable
data class AggregationArrayOperatorsResult(
	val _id: ObjectId,
	val result: Boolean,
)

@Serializable
data class AggregationCountResult(val count: Int)

@Serializable
data class AggregationGroupResult(
	val _id: ObjectId? = null,
	val total: Int = 0,
	val ages: List<Int> = emptyList(),
	val name: String? = null,
	val oldest: Int? = null,
	val youngest: Int? = null,
)

fun SuiteDsl.verifyAggregationOperations(
	client: Prepared<MongoClient>,
) = suite("Aggregation operations") {
	val collection by client.collection<AggregationOperationsUser>("operation-aggregation-users")
	val arrayOperatorsCollection by client.collection<AggregationArrayOperatorsUser>("operation-aggregation-array-operators")

	test("Aggregate all") {
		collection().insertMany(
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Alice",
				age = 30,
			),
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Bob",
				age = 25,
			),
		)

		check(collection().aggregate().toString() matches """.+MongoCollection\(.+\).aggregate\(\[\]\)""")

		val results = collection().aggregate().toList()
		check(results.size == 2)
	}

	suite("Logic aggregation") {
		test("Reduce a list into a single boolean with all()") {
			val allValuesTrueId = arrayOperatorsCollection().newId()
			val someValuesFalseId = arrayOperatorsCollection().newId()

			arrayOperatorsCollection().insertMany(
				AggregationArrayOperatorsUser(
					_id = allValuesTrueId,
					booleans = listOf(true, true),
					values = emptyList(),
				),
				AggregationArrayOperatorsUser(
					_id = someValuesFalseId,
					booleans = listOf(true, false),
					values = emptyList(),
				),
			)

			val results = arrayOperatorsCollection().aggregate()
				.set {
					AggregationArrayOperatorsResult::result set AggregationArrayOperatorsUser::booleans.all()
				}
				.toList()
			val resultsById = results.associateBy { it._id }

			check(resultsById[allValuesTrueId]?.result == true)
			check(resultsById[someValuesFalseId]?.result == false)
		}

		test("Reduce a literal boolean list into a single boolean with any()") {
			val id = arrayOperatorsCollection().newId()
			arrayOperatorsCollection().insertOne(
				AggregationArrayOperatorsUser(
					_id = id,
					booleans = emptyList(),
					values = emptyList(),
				),
			)

			val result = arrayOperatorsCollection().aggregate()
				.match { AggregationArrayOperatorsUser::_id eq id }
				.set {
					AggregationArrayOperatorsResult::result set of(listOf(false, true)).any()
				}
				.first()

			check(result.result)
		}

		test("Reduce an arbitrary list into a boolean with none()") {
			val noValuesAboveThreeId = arrayOperatorsCollection().newId()
			val someValuesAboveThreeId = arrayOperatorsCollection().newId()

			arrayOperatorsCollection().insertMany(
				AggregationArrayOperatorsUser(
					_id = noValuesAboveThreeId,
					booleans = emptyList(),
					values = listOf(1, 2),
				),
				AggregationArrayOperatorsUser(
					_id = someValuesAboveThreeId,
					booleans = emptyList(),
					values = listOf(1, 4),
				),
			)

			val results = arrayOperatorsCollection().aggregate()
				.set {
					AggregationArrayOperatorsResult::result set AggregationArrayOperatorsUser::values.none { it gt 3 }
				}
				.toList()
			val resultsById = results.associateBy { it._id }

			check(resultsById[noValuesAboveThreeId]?.result == true)
			check(resultsById[someValuesAboveThreeId]?.result == false)
		}
	}

	test("Aggregate with match") {
		collection().insertMany(
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Alice",
				age = 30,
			),
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Bob",
				age = 17,
			),
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Charlie",
				age = 22,
			),
		)

		val results = collection().aggregate()
			.match { AggregationOperationsUser::age gte 18 }
			.toList()

		check(results.all { it.age >= 18 })
		check(results.none { it.name == "Bob" })
	}

	test("Aggregate with limit") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 25),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 22),
			AggregationOperationsUser(_id = collection().newId(), name = "Diana", age = 28),
		)

		val results = collection()
			.aggregate()
			.limit(2)
			.toList()
		check(results.size == 2)
	}

	test("Aggregate with skip") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 25),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 22),
		)

		val results = collection()
			.aggregate()
			.skip(1)
			.toList()
		check(results.size == 2)
	}

	test("Aggregate with sort ascending") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 22),
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 25),
		)

		val results = collection().aggregate()
			.sort { ascending(AggregationOperationsUser::age) }
			.toList()
		check(results.map { it.age } == listOf(22, 25, 30))
	}

	test("Aggregate with sort descending") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 22),
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 25),
		)

		val results = collection().aggregate()
			.sort { descending(AggregationOperationsUser::age) }
			.toList()
		check(results.map { it.age } == listOf(30, 25, 22))
	}

	test("Aggregate with set") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 20),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 25),
		)

		val results = collection().aggregate()
			.set { AggregationOperationsUser::age set 99 }
			.toList()
		check(results.all { it.age == 99 })
	}

	test("Aggregate with sample") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 25),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 22),
		)

		val results = collection()
			.aggregate()
			.sample(1)
			.toList()
		check(results.size == 1)
	}

	test("Aggregate with countTo") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 25),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 22),
		)

		val result = collection().aggregate()
			.countTo(AggregationCountResult::count)
			.first()
		check(result.count == 3)
	}

	test("Aggregate with group sum") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 10),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 20),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 30),
		)

		val result = collection().aggregate()
			.group {
				AggregationGroupResult::total sum AggregationOperationsUser::age
			}
			.first()
		check(result.total == 60)
	}

	test("Aggregate with group push") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 10),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 10),
		)

		val result = collection().aggregate()
			.sort { ascending(AggregationOperationsUser::age) }
			.group {
				AggregationGroupResult::ages push AggregationOperationsUser::age
			}
			.first()
		check(result.ages == listOf(10, 10, 30))
	}

	test("Aggregate with group first") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 10),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 20),
		)

		val result = collection().aggregate()
			.sort { ascending(AggregationOperationsUser::age) }
			.group {
				AggregationGroupResult::name first AggregationOperationsUser::name
			}
			.first()
		check(result.name == "Bob")
	}

	test("Aggregate with group last") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 10),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 20),
		)

		val result = collection().aggregate()
			.sort { ascending(AggregationOperationsUser::age) }
			.group {
				AggregationGroupResult::name last AggregationOperationsUser::name
			}
			.first()
		check(result.name == "Alice")
	}

	test("Aggregate with group max") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 10),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 20),
		)

		val result = collection().aggregate()
			.group {
				AggregationGroupResult::oldest max AggregationOperationsUser::age
			}
			.first()
		check(result.oldest == 30)
	}

	test("Aggregate with group min") {
		collection().insertMany(
			AggregationOperationsUser(_id = collection().newId(), name = "Alice", age = 30),
			AggregationOperationsUser(_id = collection().newId(), name = "Bob", age = 10),
			AggregationOperationsUser(_id = collection().newId(), name = "Charlie", age = 20),
		)

		val result = collection().aggregate()
			.group {
				AggregationGroupResult::youngest min AggregationOperationsUser::age
			}
			.first()
		check(result.youngest == 10)
	}

	test("toString representation of a complex aggregation") {
		val request = collection().aggregate()
			.sort { ascending(AggregationOperationsUser::age) }
			.match { AggregationOperationsUser::age gte 18 }
			.sample(1)

		check(request.toString() matches $$""".+MongoCollection\(.+\).aggregate\(\[\{"\$sort": \{"age": 1\}\}, \{"\$match": \{"age": \{"\$gte": 18\}\}\}, \{"\$sample": \{"size": 1\}\}\]\)""")
	}

	test("toString representation of a filtered aggregation") {
		val request = collection()
			.filter { AggregationOperationsUser::name gt "Bob" }
			.aggregate()

		check(request.toString() matches $$""".+MongoCollection\(.+\).aggregate\(\[\{"\$match": \{"name": \{"\$gt": "Bob"\}\}\}\]\)""")
	}

	test("Debug mode") {
		collection().insertMany(
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Alice",
				age = 30,
			),
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Bob",
				age = 17,
			),
			AggregationOperationsUser(
				_id = collection().newId(),
				name = "Charlie",
				age = 22,
			),
		)

		val results = collection().aggregate()
			.match { AggregationOperationsUser::age gte 18 }
			.sort { ascending(AggregationOperationsUser::age) }
			.limit(1)
			.debug()

		println("Results: $results")

		check(results.stages.size == 4)

		// Raw pipeline: before the first stage
		val zero = results.stages[0]
		check(zero is MongoAggregationPipeline.StageDebugReport.Success)
		check(zero.stage.isEmpty())
		check(zero.results.size == 3)

		// $match
		val one = results.stages[1]
		check(one is MongoAggregationPipeline.StageDebugReport.Success)
		check(one.stage[$$"$match"] != null)
		check(one.results.size == 2)
		check(one.results[0]["name"]?.decodeString() == "Alice")

		// $sort
		val two = results.stages[2]
		check(two is MongoAggregationPipeline.StageDebugReport.Success)
		check(two.stage[$$"$sort"] != null)
		check(two.results.size == 2)
		check(two.results[0]["name"]?.decodeString() == "Charlie")

		// $limit
		val three = results.stages[3]
		check(three is MongoAggregationPipeline.StageDebugReport.Success)
		check(three.stage[$$"$limit"] != null)
		check(three.results.size == 1)
		check(three.results[0]["name"]?.decodeString() == "Charlie")
	}
}
