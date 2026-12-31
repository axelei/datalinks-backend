package net.krusher.datalinks.application.handler.tasks;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.jbosslog.JBossLog;
import net.krusher.datalinks.engineering.model.domain.page.PageService;

import java.util.Comparator;
import java.util.List;

@JBossLog
@ApplicationScoped
public class LinkerCommandHandler {

    private final PageService pageService;
    private final LinkProcessorHelper linkProcessorHelper;

    @Inject
    public LinkerCommandHandler(PageService pageService, LinkProcessorHelper linkProcessorHelper) {
        this.pageService = pageService;
        this.linkProcessorHelper = linkProcessorHelper;
    }

    public void handler() {
        // Longest first, so that "Red Fox" wins over "Fox".
        final List<String> targets = pageService.findUnrestrictedTitles().stream().sorted(Comparator.comparingInt(String::length).reversed()).toList();
        pageService.findAllTitles().parallelStream().forEach(title -> {
            log.infof("Processing title: %s", title);
            linkProcessorHelper.processLinkerForTitle(title, targets);
        });
    }



}
