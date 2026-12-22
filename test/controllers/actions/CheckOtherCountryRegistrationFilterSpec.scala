/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers.actions

import base.SpecBase
import config.FrontendAppConfig
import controllers.revalidation.routes as revalidateRoutes
import controllers.routes
import models.UserAnswers
import models.core.{Match, TraderId}
import models.requests.AuthenticatedDataRequest
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.when
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.mvc.Result
import play.api.mvc.Results.Redirect
import play.api.test.FakeRequest
import play.api.test.Helpers.running
import repositories.AuthenticatedUserAnswersRepository
import services.CoreRegistrationValidationService
import uk.gov.hmrc.domain.Vrn
import utils.FutureSyntax.FutureOps

import java.time.LocalDate
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class CheckOtherCountryRegistrationFilterSpec extends SpecBase with MockitoSugar with BeforeAndAfterEach {

  private val mockSessionRepository: AuthenticatedUserAnswersRepository = mock[AuthenticatedUserAnswersRepository]

  private val genericMatch = Match(
    TraderId("333333333"),
    None,
    "DE",
    Some(2),
    None,
    None,
    None,
    None
  )

  class Harness(service: CoreRegistrationValidationService, appConfig: FrontendAppConfig, revalidateSavedAnswers: Boolean = false) extends
    CheckOtherCountryRegistrationFilterImpl(None, service, appConfig, stubClockAtArbitraryDate, revalidateSavedAnswers, mockSessionRepository) {
    def callFilter(request: AuthenticatedDataRequest[_]): Future[Option[Result]] = filter(request)
  }

  private val mockCoreRegistrationValidationService = mock[CoreRegistrationValidationService]

  ".filter" - {

    "when other country registration validation toggle is true" - {

      "when matchType is FixedEstablishmentActiveNETP" - {

        "must redirect to AlreadyRegisteredOtherCountry page when the user is registered in another OSS service" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            when(mockSessionRepository.set(any[UserAnswers]())) thenReturn true.toFuture
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn
              Future.successful(Option(genericMatch.copy(exclusionStatusCode = None)))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(routes.AlreadyRegisteredOtherCountryController.onPageLoad(genericMatch.memberState).url))
          }
        }

        "must redirect to RevalidateAlreadyRegistered page when the user is registered in another OSS service and revalidateSavedAnswers is true" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn
              Future.successful(Option(genericMatch.copy(exclusionStatusCode = None)))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig, revalidateSavedAnswers = true)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(revalidateRoutes.RevalidateAlreadyRegisteredController.onPageLoad().url))
          }
        }
      }

      "when matchType is OtherMSNETPActiveNETP" - {

        "must redirect to AlreadyRegisteredOtherCountry page when the user is registered in another OSS service" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionStatusCode = None)

            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(routes.AlreadyRegisteredOtherCountryController.onPageLoad(expectedMatch.memberState).url))
          }
        }

        "must redirect to RevalidateAlreadyRegistered page when the user is registered in another OSS service and revalidateSavedAnswers is true" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionStatusCode = None)

            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig, revalidateSavedAnswers = true)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(revalidateRoutes.RevalidateAlreadyRegisteredController.onPageLoad().url))
          }
        }
      }

      "when matchType = OtherMSNETPQuarantinedNETP" - {

        "must redirect to OtherCountryExcludedAndQuarantinedController page when the user is excluded and quarantined from OSS" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionStatusCode = Some(4), exclusionEffectiveDate = Some(LocalDate.of(2024, 10, 10)))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(routes.OtherCountryExcludedAndQuarantinedController.onPageLoad(
              expectedMatch.memberState, expectedMatch.exclusionEffectiveDate.get.toString).url))
          }
        }

        "must redirect to RevalidateQuarantinedTrader page when the user is excluded and quarantined from OSS and revalidateSavedAnswers is true" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionStatusCode = Some(4), exclusionEffectiveDate = Some(LocalDate.of(2024, 10, 10)))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig, revalidateSavedAnswers = true)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(revalidateRoutes.RevalidateQuarantinedTraderController.onPageLoad(
              expectedMatch.exclusionEffectiveDate.get.toString).url
            ))
          }
        }

        "must not redirect when the exclusionEffectiveDate is past quarantined cut off date" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val exclusionDate = LocalDate.now(stubClockAtArbitraryDate).minusYears(2).minusDays(1)

            val expectedMatch = genericMatch.copy(exclusionStatusCode = Some(4), exclusionEffectiveDate = Some(exclusionDate))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe None
          }
        }
      }

      "when matchType = FixedEstablishmentQuarantinedNETP" - {

        "must redirect to OtherCountryExcludedAndQuarantinedController page when the user is excluded and quarantined from OSS" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionStatusCode = Some(4), exclusionEffectiveDate = Some(LocalDate.of(2024, 10, 10)))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(routes.OtherCountryExcludedAndQuarantinedController.onPageLoad(
              expectedMatch.memberState, expectedMatch.exclusionEffectiveDate.get.toString).url))
          }
        }

        "must redirect to RevalidateQuarantinedTrader page when the user is excluded and quarantined from OSS and revalidateSavedAnswers is true" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionStatusCode = Some(4), exclusionEffectiveDate = Some(LocalDate.of(2024, 10, 10)))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig, revalidateSavedAnswers = true)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(revalidateRoutes.RevalidateQuarantinedTraderController.onPageLoad(
              expectedMatch.exclusionEffectiveDate.get.toString).url
            ))
          }
        }

        "must not redirect when the exclusionEffectiveDate is past quarantined cut off date" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val exclusionDate = LocalDate.now(stubClockAtArbitraryDate).minusYears(2).minusDays(1)

            val expectedMatch = genericMatch.copy(exclusionStatusCode = Some(4), exclusionEffectiveDate = Some(exclusionDate))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe None
          }
        }
      }

      "when any matchType and exclusion code is 4" - {

        "must redirect to OtherCountryExcludedAndQuarantinedController page when the user is excluded and quarantined from OSS" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionEffectiveDate = Some(LocalDate.of(2024, 10, 10)), exclusionStatusCode = Some(4))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(routes.OtherCountryExcludedAndQuarantinedController.onPageLoad(
              expectedMatch.memberState, expectedMatch.exclusionEffectiveDate.get.toString).url))
          }
        }

        "must redirect to RevalidateQuarantinedTrader page when the user is excluded and quarantined from OSS and revalidateSavedAnswers is true" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionEffectiveDate = Some(LocalDate.of(2024, 10, 10)), exclusionStatusCode = Some(4))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig, revalidateSavedAnswers = true)

            val result = controller.callFilter(request).futureValue

            result mustBe Some(Redirect(revalidateRoutes.RevalidateQuarantinedTraderController.onPageLoad(
              expectedMatch.exclusionEffectiveDate.get.toString).url
            ))
          }
        }

        "must not redirect when the exclusionEffectiveDate is past quarantined cut off date" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val exclusionDate = LocalDate.now(stubClockAtArbitraryDate).minusYears(2).minusDays(1)

            val expectedMatch = genericMatch.copy(exclusionStatusCode = Some(6), exclusionEffectiveDate = Some(exclusionDate))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).futureValue

            result mustBe None
          }
        }
      }

      "when there is no exclusion effective date" - {

        "must throw an illegal state exception" in {

          val vrn = Vrn("333333331")
          val app = applicationBuilder(None)
            .configure(
              "features.other-country-reg-validation-enabled" -> true
            )
            .overrides(
              bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
            ).build()

          running(app) {

            val expectedMatch = genericMatch.copy(exclusionEffectiveDate = None, exclusionStatusCode = Some(4))
            when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(Option(expectedMatch))

            val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
            val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
            val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

            val result = controller.callFilter(request).failed

            whenReady(result) { exp =>
              exp mustBe a[IllegalStateException]
              exp.getMessage must include(s"Exclusion status code ${expectedMatch.exclusionStatusCode} didn't include an expected exclusion effective date")
            }

          }
        }
      }
    }

    "must return none when the user is not registered in another OSS service" in {

      val vrn = Vrn("333333331")
      val app = applicationBuilder(None)
        .configure(
          "features.other-country-reg-validation-enabled" -> true
        )
        .overrides(
          bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
        ).build()

      running(app) {

        when(mockCoreRegistrationValidationService.searchUkVrn(eqTo(vrn))(any(), any())) thenReturn Future.successful(None)

        val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
        val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
        val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

        val result = controller.callFilter(request).futureValue

        result mustBe None
      }
    }
  }

  "when other country registration validation toggle is false" - {

    "must return None" in {

      val vrn = Vrn("333333331")
      val app = applicationBuilder(None)
        .configure(
          "features.other-country-reg-validation-enabled" -> false
        )
        .overrides(
          bind[CoreRegistrationValidationService].toInstance(mockCoreRegistrationValidationService)
        ).build()

      running(app) {

        val request = AuthenticatedDataRequest(FakeRequest(), testCredentials, vrn, None, emptyUserAnswers, None, 0, None)
        val frontendAppConfig = app.injector.instanceOf[FrontendAppConfig]
        val controller = new Harness(mockCoreRegistrationValidationService, frontendAppConfig)

        val result = controller.callFilter(request).futureValue

        result mustBe None
      }
    }
  }
}
