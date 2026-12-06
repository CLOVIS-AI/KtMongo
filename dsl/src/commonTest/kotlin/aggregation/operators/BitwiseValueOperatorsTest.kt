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

@file:OptIn(LowLevelApi::class)

package opensavvy.ktmongo.dsl.aggregation.operators

import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.aggregation.TestPipeline
import opensavvy.ktmongo.dsl.aggregation.shouldBeBson
import opensavvy.ktmongo.dsl.multiContextSuite

val BitwiseValueOperatorsTest by multiContextSuite {

	class Target(
		val score: Int,
		val longScore: Long,
		val otherLongScore: Long,
	)

	test("\$bitAnd") {
		TestPipeline<Target>()
			.set {
				Target::score set (Target::score bitAnd 3 bitAnd 5)
				Target::longScore set (Target::longScore bitAnd Target::otherLongScore bitAnd 5L)
			}
			.shouldBeBson($$"""
				[
					{
						"$set": {
							"score": {
								"$bitAnd": [
									"$score",
									{
										"$literal": 3
									},
									{
										"$literal": 5
									}
								]
							},
							"longScore": {
								"$bitAnd": [
									"$longScore",
									"$otherLongScore",
									{
										"$literal": 5
									}
								]
							}
						}
					}
				]
			""".trimIndent())
	}

	test("\$bitNot") {
		TestPipeline<Target>()
			.set {
				Target::score set bitNot(Target::score)
				Target::longScore set bitNot(Target::longScore)
			}
			.shouldBeBson($$"""
				[
					{
						"$set": {
							"score": {
								"$bitNot": "$score"
							},
							"longScore": {
								"$bitNot": "$longScore"
							}
						}
					}
				]
			""".trimIndent())
	}

	test("\$bitOr") {
		TestPipeline<Target>()
			.set {
				Target::score set (Target::score bitOr 3 bitOr 5)
				Target::longScore set (Target::longScore bitOr Target::otherLongScore bitOr 5L)
			}
			.shouldBeBson($$"""
				[
					{
						"$set": {
							"score": {
								"$bitOr": [
									"$score",
									{
										"$literal": 3
									},
									{
										"$literal": 5
									}
								]
							},
							"longScore": {
								"$bitOr": [
									"$longScore",
									"$otherLongScore",
									{
										"$literal": 5
									}
								]
							}
						}
					}
				]
			""".trimIndent())
	}

	test("\$bitXor") {
		TestPipeline<Target>()
			.set {
				Target::score set (Target::score bitXor 3 bitXor 5)
				Target::longScore set (Target::longScore bitXor Target::otherLongScore bitXor 5L)
			}
			.shouldBeBson($$"""
				[
					{
						"$set": {
							"score": {
								"$bitXor": [
									"$score",
									{
										"$literal": 3
									},
									{
										"$literal": 5
									}
								]
							},
							"longScore": {
								"$bitXor": [
									"$longScore",
									"$otherLongScore",
									{
										"$literal": 5
									}
								]
							}
						}
					}
				]
			""".trimIndent())
	}
}