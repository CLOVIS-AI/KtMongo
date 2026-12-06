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

package opensavvy.ktmongo.utils.kmongo

import kotlinx.serialization.SerialName
import opensavvy.ktmongo.dsl.LowLevelApi
import opensavvy.ktmongo.dsl.path.Path
import opensavvy.ktmongo.dsl.path.PathSegment
import opensavvy.ktmongo.dsl.path.PropertyNameStrategy
import opensavvy.ktmongo.dsl.path.div
import org.bson.codecs.pojo.annotations.BsonId
import org.litote.kmongo.property.KPropertyPath
import kotlin.reflect.KProperty1
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.jvm.javaField

class KMongoNameStrategy(
	private val default: PropertyNameStrategy = PropertyNameStrategy.Default,
) : PropertyNameStrategy {

	@LowLevelApi
	override fun pathOf(property: KProperty1<*, *>): Path {
		if (property is KPropertyPath<*, *>) {
			// Not great, but Kotlin can't have property names that contain dots, and KMongo doesn't provide any other API for this.
			val segments = property.name.split('.')
			return segments.drop(1).fold(Path(segments.first())) { parent, segment ->
				val pathSegment = when {
					segment == "$" -> PathSegment.Positional

					segment == "$[]" -> PathSegment.AllPositional

					segment.startsWith("$[") && segment.endsWith("]") ->
						PathSegment.FilteredPositional(segment.substring(2, segment.lastIndex))

					else -> segment.toIntOrNull()?.let { PathSegment.Indexed(it) } ?: PathSegment.Field(segment)
				}
				parent / pathSegment
			}
		}

		val bsonId = property.javaField?.annotations?.filterIsInstance<BsonId>()?.firstOrNull()
		val serialName = property.findAnnotation<SerialName>()

		if (serialName != null)
			return Path(serialName.value)

		if (bsonId != null)
			return Path("_id")

		return default.pathOf(property)
	}
}
