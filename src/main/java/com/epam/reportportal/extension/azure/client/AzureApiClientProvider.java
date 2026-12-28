package com.epam.reportportal.extension.azure.client;

import static com.epam.reportportal.base.infrastructure.rules.exception.ErrorType.UNABLE_INTERACT_WITH_INTEGRATION;

import com.epam.reportportal.base.infrastructure.persistence.entity.integration.Integration;
import com.epam.reportportal.base.infrastructure.rules.exception.ReportPortalException;
import com.epam.reportportal.extension.azure.rest.client.ApiClient;
import com.epam.reportportal.extension.azure.rest.client.auth.HttpBasicAuth;
import com.epam.reportportal.extension.bugtracking.BtsConstants;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.jasypt.util.text.BasicTextEncryptor;

public class AzureApiClientProvider {

  private static final String AUTH_NAME = "accessToken";

  private final BasicTextEncryptor textEncryptor;

  public AzureApiClientProvider(BasicTextEncryptor textEncryptor) {
    this.textEncryptor = textEncryptor;
  }

  public ApiClient provide(Integration integration) {
    String personalAccessToken = textEncryptor.decrypt(
        BtsConstants.OAUTH_ACCESS_KEY.getParam(integration.getParams(), String.class)
            .orElseThrow(() -> new ReportPortalException(UNABLE_INTERACT_WITH_INTEGRATION,
                "OAUTH key cannot be NULL"
            )));
    ApiClient client = new ApiClient();
    HttpBasicAuth basicAuth = (HttpBasicAuth) client.getAuthentication(AUTH_NAME);
    basicAuth.setPassword(personalAccessToken);
    return client;
  }

  /**
   * Points the client at the server of the integration URL and returns the organization (Azure
   * DevOps Services) or collection (Azure DevOps Server) from it. The organization or collection is
   * the last path segment; everything before it is the base path, so both
   * {@code https://dev.azure.com/my-org} and an on-premise
   * {@code https://ado.example.com:8080/tfs/DefaultCollection} are supported.
   *
   * @param client          client to configure
   * @param organizationUrl URL of the organization or collection
   * @return organization or collection name
   */
  public String extractOrganizationName(ApiClient client, String organizationUrl) {
    URI uri = parseUrl(organizationUrl);
    List<String> rawSegments = pathSegments(uri.getRawPath());
    if (rawSegments.isEmpty()) {
      throw new ReportPortalException(UNABLE_INTERACT_WITH_INTEGRATION,
          "Azure DevOps URL must include the organization or collection");
    }
    StringBuilder basePath = new StringBuilder(uri.getScheme()).append("://")
        .append(uri.getRawAuthority());
    rawSegments.subList(0, rawSegments.size() - 1).forEach(it -> basePath.append('/').append(it));
    client.setBasePath(basePath.toString());
    // the client encodes the organization itself, so it is returned decoded
    List<String> segments = pathSegments(uri.getPath());
    return segments.get(segments.size() - 1);
  }

  private static List<String> pathSegments(String path) {
    return Arrays.stream(StringUtils.defaultString(path).split("/"))
        .filter(StringUtils::isNotEmpty)
        .toList();
  }

  private static URI parseUrl(String organizationUrl) {
    try {
      URI uri = new URI(StringUtils.trimToEmpty(organizationUrl));
      if (uri.getRawAuthority() == null || !StringUtils.equalsAnyIgnoreCase(uri.getScheme(), "http",
          "https")) {
        throw new URISyntaxException(organizationUrl, "Not an absolute http(s) URL");
      }
      return uri;
    } catch (URISyntaxException e) {
      throw new ReportPortalException(UNABLE_INTERACT_WITH_INTEGRATION, "Invalid Azure DevOps URL");
    }
  }
}
