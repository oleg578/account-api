package org.devcorner.accountapi.tables.count;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "tables_count")
@Getter
public class TableCount {
    @Id
    @Column(name = "table_name")
    private String tableName;

    @Column(name = "row_count", nullable = false)
    private Long rowCount;
}
