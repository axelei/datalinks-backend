package net.krusher.datalinks.application.handler.page;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class BlockPageCommand {
    private String title;
    private Integer readBlock;
    private Integer writeBlock;
    private UUID loginToken;
}
