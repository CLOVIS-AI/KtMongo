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

package opensavvy.ktmongo.utils.kmongo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.path.FieldDsl
import opensavvy.ktmongo.dsl.path.Path
import opensavvy.ktmongo.dsl.path.PathSegment
import opensavvy.ktmongo.dsl.path.div
import opensavvy.prepared.runner.testballoon.preparedSuite
import opensavvy.prepared.suite.prepared
import org.bson.codecs.pojo.annotations.BsonId
import org.litote.kmongo.*
import kotlin.reflect.KProperty1
import kotlin.reflect.jvm.javaField

@Serializable
data class NameStrategyProfile(val name: String)

private data class KMongoPathAccess(val timestamp: String)

private data class KMongoPathContainer(val accesses: List<KMongoPathAccess>)

val KMongoNameStrategyTest by preparedSuite {

	val fieldDsl by prepared {
		FieldDsl(KMongoNameStrategy())
	}

	test("BsonId") {
		@Serializable
		data class Test1(
			@field:BsonId
			val a: NameStrategyProfile,
		)

		check(BsonId() in Test1::a.javaField?.annotations.orEmpty())

		with(fieldDsl()) {
			check((Test1::a / NameStrategyProfile::name).toString() == "_id.name")
		}
	}

	test("SerialName") {
		@Serializable
		data class Test2(
			@property:SerialName("foo")
			val a: NameStrategyProfile,
		)

		check(SerialName("foo") in Test2::a.annotations)

		with(fieldDsl()) {
			check((Test2::a / NameStrategyProfile::name).toString() == "foo.name")
		}
	}

	suite("KMongo path operators") {
		test("Nested property") {
			data class Profile(
				val name: String,
			)

			data class Test(
				val profile: Profile,
			)

			// We're not in the KtMongo DSL, so this is a KMongo operator
			val path: KProperty1<Test, String?> = Test::profile / Profile::name
			// If we were in KtMongo, the type would be Field<>

			check(KMongoNameStrategy().pathOf(path) == Path("profile") / PathSegment.Field("name"))
		}

		test("Deeply nested property") {
			data class SubProfile(
				val detail: String,
			)

			data class Profile(
				val sub: SubProfile,
			)

			data class Test(
				val profile: Profile,
			)

			val path: KProperty1<Test, String?> = Test::profile / Profile::sub / SubProfile::detail

			check(KMongoNameStrategy().pathOf(path) == Path("profile") / PathSegment.Field("sub") / PathSegment.Field("detail"))
		}

		test("Indexed collection position") {
			val path = KMongoPathContainer::accesses.pos(0) / KMongoPathAccess::timestamp

			check(KMongoNameStrategy().pathOf(path) == Path("accesses") / PathSegment.Indexed(0) / PathSegment.Field("timestamp"))
		}

		test("Positional collection operator") {
			val path = KMongoPathContainer::accesses.posOp / KMongoPathAccess::timestamp

			check(KMongoNameStrategy().pathOf(path) == Path("accesses") / PathSegment.Positional / PathSegment.Field("timestamp"))
		}

		test("All-positional collection operator") {
			val path = KMongoPathContainer::accesses.allPosOp / KMongoPathAccess::timestamp

			check(KMongoNameStrategy().pathOf(path) == Path("accesses") / PathSegment.AllPositional / PathSegment.Field("timestamp"))
		}

		test("Filtered-positional collection operator") {
			val path = KMongoPathContainer::accesses.filteredPosOp("access") / KMongoPathAccess::timestamp

			check(KMongoNameStrategy().pathOf(path) == Path("accesses") / PathSegment.FilteredPositional("access") / PathSegment.Field("timestamp"))
		}
	}

}
