package com.epam.reportportal.extension.azure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.epam.reportportal.base.infrastructure.rules.exception.ReportPortalException;
import com.epam.reportportal.extension.azure.rest.client.ApiClient;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AzureApiClientProviderTest {

  private final AzureApiClientProvider provider = new AzureApiClientProvider(null);

  @ParameterizedTest
  @CsvSource({
      "https://dev.azure.com/my-org, https://dev.azure.com, my-org",
      "https://dev.azure.com/my-org/, https://dev.azure.com, my-org",
      "http://ado.example.com/DefaultCollection, http://ado.example.com, DefaultCollection",
      "https://ado.example.com:8443/tfs/DefaultCollection, https://ado.example.com:8443/tfs, DefaultCollection",
      "https://ado.example.com/tfs/Default%20Collection, https://ado.example.com/tfs, Default Collection",
  })
  void pointsClientAtServerAndReturnsOrganization(String url, String basePath, String organization) {
    ApiClient client = new ApiClient();

    String result = provider.extractOrganizationName(client, url);

    assertEquals(organization, result);
    assertEquals(basePath, client.getBasePath());
  }

  @ParameterizedTest
  @ValueSource(strings = {"https://dev.azure.com", "https://dev.azure.com/", "dev.azure.com/my-org",
      "ftp://dev.azure.com/my-org", "not a url"})
  void rejectsUrlWithoutOrganization(String url) {
    assertThrows(ReportPortalException.class,
        () -> provider.extractOrganizationName(new ApiClient(), url));
  }
}
