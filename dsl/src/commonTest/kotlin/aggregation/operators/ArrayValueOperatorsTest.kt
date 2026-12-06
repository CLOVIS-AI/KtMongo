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

@file:OptIn(LowLevelApi::class)

package opensavvy.ktmongo.dsl.aggregation.operators

import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.aggregation.TestPipeline
import opensavvy.ktmongo.dsl.aggregation.Value
import opensavvy.ktmongo.dsl.aggregation.shouldBeBson
import opensavvy.ktmongo.dsl.multiContextSuite

val ArrayValueOperatorsTest by multiContextSuite {

	class User(
		val name: String,
		val age: Int,
	)

	class Target(
		val numbers: List<Int>,
		val booleans: List<Boolean>,
		val users: List<User>,
		val results: List<Any>,
		val result: Double,
		val booleanResult: Boolean,
	)

	suite($$"$allElementsTrue") {
		test("Usage with a list of booleans") {
			TestPipeline<Target>()
				.set {
					Target::booleanResult set Target::booleans.all()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"booleanResult": {
									"$allElementsTrue": ["$booleans"]
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a predicate") {
			TestPipeline<Target>()
				.set {
					Target::booleanResult set Target::numbers.all { it gt 3 }
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"booleanResult": {
									"$allElementsTrue": [
										{
											"$map": {
												"input": "$numbers",
												"as": "this",
												"in": {
													"$gt": ["$$this", {"$literal": 3}]
												}
											}
										}
									]
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a literal list") {
			TestPipeline<Target>()
				.set {
					Target::booleanResult set listOf(true, false, true).all()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"booleanResult": {
									"$allElementsTrue": [
										{"$literal": [true, false, true]}
									]
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite($$"$anyElementTrue") {
		test("Usage with a list of booleans") {
			TestPipeline<Target>()
				.set {
					Target::booleanResult set Target::booleans.any()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"booleanResult": {
									"$anyElementTrue": ["$booleans"]
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a predicate") {
			TestPipeline<Target>()
				.set {
					Target::booleanResult set Target::numbers.any { it gt 3 }
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"booleanResult": {
									"$anyElementTrue": [
										{
											"$map": {
												"input": "$numbers",
												"as": "this",
												"in": {
													"$gt": ["$$this", {"$literal": 3}]
												}
											}
										}
									]
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite("none") {
		test("Usage with a list of booleans") {
			TestPipeline<Target>()
				.set {
					Target::booleanResult set Target::booleans.none()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"booleanResult": {
									"$not": [
										{
											"$anyElementTrue": ["$booleans"]
										}
									]
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a predicate") {
			TestPipeline<Target>()
				.set {
					Target::booleanResult set Target::numbers.none { it gt 3 }
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"booleanResult": {
									"$not": [
										{
											"$anyElementTrue": [
												{
													"$map": {
														"input": "$numbers",
														"as": "this",
														"in": {
															"$gt": ["$$this", {"$literal": 3}]
														}
													}
												}
											]
										}
									]
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite($$"$filter") {
		test("Usage with a list of integers") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.filter {
							it gt 3
						}
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"results": {
									"$filter": {
										"input": "$numbers",
										"as": "this",
										"cond": {
											"$gt": [
												"$$this",
												{"$literal": 3}
											]
										}
									}
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a limit") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.filter(limit = 4) {
							it gt 3
						}
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"results": {
									"$filter": {
										"input": "$numbers",
										"as": "this",
										"cond": {
											"$gt": [
												"$$this",
												{"$literal": 3}
											]
										},
										"limit": {"$literal": 4}
									}
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with another variable name") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.filter(variableName = "foo") {
							it gt 3
						}
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"results": {
									"$filter": {
										"input": "$numbers",
										"as": "foo",
										"cond": {
											"$gt": [
												"$$foo",
												{"$literal": 3}
											]
										}
									}
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite($$"$map") {
		test("Usage with a list of integers") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.map {
							it + 4
						}
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"results": {
									"$map": {
										"input": "$numbers",
										"as": "this",
										"in": {
											"$add": [
												"$$this",
												{"$literal": 4}
											]
										}
									}
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a variable name") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.map(variableName = "foo") {
							it + 4
						}
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"results": {
									"$map": {
										"input": "$numbers",
										"as": "foo",
										"in": {
											"$add": [
												"$$foo",
												{"$literal": 4}
											]
										}
									}
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a type conversion") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.map {
							it eq 4
						}
						.also {
							@Suppress("UnusedVariable", "unused")
							val foo: Value<Target, List<Boolean>> = it // Ensure that the type doesn't change
						}
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"results": {
									"$map": {
										"input": "$numbers",
										"as": "this",
										"in": {
											"$eq": [
												"$$this",
												{"$literal": 4}
											]
										}
									}
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a child field") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::users
						.map {
							it / User::name
						}
						.also {
							@Suppress("UnusedVariable", "unused")
							val foo: Value<Target, List<String>> = it // Ensure that the type doesn't change
						}
				}
				.shouldBeBson($$$"""
					[
						{
							"$set": {
								"results": {
									"$map": {
										"input": "$users",
										"as": "this",
										"in": {
											"$getField": {
												"input": "$$this",
												"field": "name"
											}
										}
									}
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite($$"$avg") {
		test("Usage with a list of integers") {
			TestPipeline<Target>()
				.set {
					Target::result set Target::numbers.average()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"result": {
									"$avg": "$numbers"
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a Kotlin list") {
			TestPipeline<Target>()
				.set {
					Target::result set listOf(of(2), of(3.54), of(Target::result)).average()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"result": {
									"$avg": [
										{
											"$literal": 2
										},
										{
											"$literal": 3.54
										},
										"$result"
									]
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Usage with a vararg") {
			TestPipeline<Target>()
				.set {
					Target::result set average(
						of(2),
						of(3.54),
						of(Target::result)
					)
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"result": {
									"$avg": [
										{
											"$literal": 2
										},
										{
											"$literal": 3.54
										},
										"$result"
									]
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite($$"$firstN") {
		test("Usage with a list of integers") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.take(5)
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"results": {
									"$firstN": {
										"input": "$numbers",
										"n": {"$literal": 5}
									}
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite($$"$lastN") {
		test("Usage with a list of integers") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.takeLast(5)
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"results": {
									"$lastN": {
										"input": "$numbers",
										"n": {"$literal": 5}
									}
								}
							}
						}
					]
				""".trimIndent())
		}
	}

	suite($$"$sortArray") {
		test("Sort by field") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::users
						.sortedBy {
							ascending(User::name)
							descending(User::age)
						}
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"results": {
									"$sortArray": {
										"input": "$users",
										"sortBy": {
											"name": 1,
											"age": -1
										}
									}
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Sort by elements (ascending)") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.sorted()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"results": {
									"$sortArray": {
										"input": "$numbers",
										"sortBy": 1
									}
								}
							}
						}
					]
				""".trimIndent())
		}

		test("Sort by elements (descending)") {
			TestPipeline<Target>()
				.set {
					Target::results set Target::numbers
						.sortedDescending()
				}
				.shouldBeBson($$"""
					[
						{
							"$set": {
								"results": {
									"$sortArray": {
										"input": "$numbers",
										"sortBy": -1
									}
								}
							}
						}
					]
				""".trimIndent())
		}
	}

}
