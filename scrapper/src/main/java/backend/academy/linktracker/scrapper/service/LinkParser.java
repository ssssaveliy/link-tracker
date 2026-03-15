package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.exception.BadRequestException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class LinkParser {

    private static final String SCHEME_HTTP = "http";
    private static final String SCHEME_HTTPS = "https";

    private static final String GITHUB_HOST = "github.com";
    private static final String STACKOVERFLOW_HOST = "stackoverflow.com";

    private static final String PATH_STACKOVERFLOW_QUESTIONS = "questions";
    private static final String PATH_STACKOVERFLOW_Q = "q";

    private static final String GIT_SUFFIX = ".git";

    public LinkParser() {
    }

    public ParsedLink parseSupported(String url) {
        URI uri = parseUri(url);

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BadRequestException("Некорректная ссылка");
        }

        String normalizedHost = host.toLowerCase();

        if (isGithubHost(normalizedHost)) {
            return parseGithub(uri);
        }

        if (isStackOverflowHost(normalizedHost)) {
            return parseStackOverflow(uri);
        }

        throw new BadRequestException("Поддерживаются только ссылки GitHub и StackOverflow");
    }

    private URI parseUri(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if (!SCHEME_HTTP.equalsIgnoreCase(scheme) && !SCHEME_HTTPS.equalsIgnoreCase(scheme)) {
                throw new BadRequestException("Некорректная ссылка");
            }
            return uri;
        } catch (BadRequestException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BadRequestException("Некорректная ссылка");
        }
    }

    private boolean isGithubHost(String host) {
        return host.equals(GITHUB_HOST) || host.endsWith("." + GITHUB_HOST);
    }

    private boolean isStackOverflowHost(String host) {
        return host.equals(STACKOVERFLOW_HOST) || host.endsWith("." + STACKOVERFLOW_HOST);
    }

    private ParsedLink parseGithub(URI uri) {
        List<String> segments = pathSegments(uri);
        if (segments.size() < 2) {
            throw new BadRequestException("Некорректный формат ссылки GitHub");
        }

        String owner = segments.get(0);
        String repo = segments.get(1);

        if (repo.endsWith(GIT_SUFFIX)) {
            repo = repo.substring(0, repo.length() - GIT_SUFFIX.length());
        }

        if (owner.isBlank() || repo.isBlank()) {
            throw new BadRequestException("Некорректный формат ссылки GitHub");
        }

        return ParsedLink.github(owner, repo);
    }

    private ParsedLink parseStackOverflow(URI uri) {
        List<String> segments = pathSegments(uri);
        if (segments.size() < 2) {
            throw new BadRequestException("Некорректный формат ссылки StackOverflow");
        }

        String first = segments.get(0);
        String idStr = null;

        if (PATH_STACKOVERFLOW_QUESTIONS.equals(first) || PATH_STACKOVERFLOW_Q.equals(first)) {
            idStr = segments.get(1);
        }

        if (idStr == null) {
            throw new BadRequestException("Некорректный формат ссылки StackOverflow");
        }

        try {
            long questionId = Long.parseLong(idStr);
            if (questionId <= 0) {
                throw new BadRequestException("Некорректный id вопроса StackOverflow");
            }
            return ParsedLink.stackoverflow(questionId);
        } catch (BadRequestException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BadRequestException("Некорректный id вопроса StackOverflow");
        }
    }

    private List<String> pathSegments(URI uri) {
        String path = uri.getPath();
        if (path == null || path.isBlank()) {
            return List.of();
        }

        String[] raw = path.split("/");
        List<String> segments = new ArrayList<>();
        for (String part : raw) {
            if (part != null && !part.isBlank()) {
                segments.add(part);
            }
        }

        return segments;
    }
}
