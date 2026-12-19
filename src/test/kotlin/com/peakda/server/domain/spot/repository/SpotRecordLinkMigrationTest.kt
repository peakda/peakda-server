package com.peakda.server.domain.spot.repository

import liquibase.Contexts
import liquibase.LabelExpression
import liquibase.Liquibase
import liquibase.database.jvm.JdbcConnection
import liquibase.resource.ClassLoaderResourceAccessor
import liquibase.resource.CompositeResourceAccessor
import liquibase.resource.DirectoryResourceAccessor
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.testcontainers.containers.PostgreSQLContainer
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import java.sql.SQLException
import java.sql.Statement

class SpotRecordLinkMigrationTest {
    @Test
    fun `기존 링크는 표시 없음으로 채우고 컬럼을 모르는 이전 코드의 저장도 막지 않는다`() {
        PostgreSQLContainer("postgres:16").use { postgres ->
            postgres.start()
            val temp = Files.createTempDirectory("spot-record-before-link-type-")
            try {
                val historicalFiles = Files.walk(Path.of("src/main/resources/db/changelog")).use { paths ->
                    paths.filter { it.toString().endsWith(".sql") && it.fileName.toString() != TARGET }
                        .sorted().map { "  - include:\n      file: " + Path.of("src/main/resources").relativize(it).toString() }.toList()
                }
                Files.writeString(temp.resolve("before-link-type.yaml"), "databaseChangeLog:\n" + historicalFiles.joinToString("\n") + "\n")
                DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { connection ->
                    CompositeResourceAccessor(DirectoryResourceAccessor(temp), ClassLoaderResourceAccessor()).use { resources ->
                        Liquibase("before-link-type.yaml", resources, JdbcConnection(connection)).update(Contexts(), LabelExpression())
                        connection.autoCommit = true
                        connection.createStatement().use { statement ->
                            statement.executeUpdate(
                                "INSERT INTO spot_records (id,spot_id,user_id,status,content_link_url,content_link_platform,created_at,updated_at) VALUES " +
                                    "(910001,10,20,'DRAFT','https://youtu.be/x','YOUTUBE',now(),now())," +
                                    "(910002,10,21,'DRAFT',null,null,now(),now())",
                            )
                        }

                        Liquibase("db/changelog/db.changelog-master.yaml", resources, JdbcConnection(connection)).update(Contexts(), LabelExpression())
                        connection.autoCommit = true
                        connection.createStatement().use { statement ->
                            assertThat(statement.linkType(910001)).isEqualTo("GENERAL")
                            assertThat(statement.linkType(910002)).isNull()

                            statement.executeUpdate(
                                "INSERT INTO spot_records (id,spot_id,user_id,status,content_link_url,content_link_platform,created_at,updated_at) " +
                                    "VALUES (910003,10,22,'DRAFT','https://youtu.be/y','YOUTUBE',now(),now())",
                            )
                            assertThat(statement.linkType(910003)).isEqualTo("GENERAL")
                            statement.executeUpdate("UPDATE spot_records SET content_link_url=null, content_link_platform=null WHERE id=910001")

                            assertThatThrownBy {
                                statement.executeUpdate("UPDATE spot_records SET content_link_type=null WHERE id=910003")
                            }.isInstanceOf(SQLException::class.java).hasMessageContaining("ck_spot_records_content_link_type_required")
                            assertThatThrownBy {
                                statement.executeUpdate("UPDATE spot_records SET affiliate_link_url='https://coupa.ng/a', affiliate_link_platform='COUPANG' WHERE id=910002")
                            }.isInstanceOf(SQLException::class.java).hasMessageContaining("ck_spot_records_affiliate_link_set")
                        }
                    }
                }
            } finally {
                Files.deleteIfExists(temp.resolve("before-link-type.yaml"))
                Files.deleteIfExists(temp)
            }
        }
    }

    private fun Statement.linkType(id: Long): String? =
        executeQuery("SELECT content_link_type FROM spot_records WHERE id=$id").use { check(it.next()); it.getString(1) }

    private companion object {
        const val TARGET = "011_add_spot_record_link_type_and_affiliate.sql"
    }
}
