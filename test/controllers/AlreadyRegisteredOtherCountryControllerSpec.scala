/*
 * Copyright 2024 HM Revenue & Customs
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

package controllers

import base.SpecBase
import connectors.RegistrationConnector
import formats.Format.dateFormatter
import models.external.ExternalEntryUrl
import models.revalidate.ActiveTraderResult
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.when
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.ActiveTraderResultQuery
import views.html.AlreadyRegisteredOtherCountryView

import java.time.LocalDate
import scala.concurrent.Future

class AlreadyRegisteredOtherCountryControllerSpec extends SpecBase with MockitoSugar with BeforeAndAfterEach {

  private val mockRegistrationConnector = mock[RegistrationConnector]

  override def beforeEach(): Unit = {
    Mockito.reset(mockRegistrationConnector)
  }

  "AlreadyRegisteredOtherCountry Controller" - {

    "must return OK and the correct view for a GET" in {

      when(mockRegistrationConnector.getSavedExternalEntry()(any())) thenReturn Future.successful(Right(ExternalEntryUrl(None)))

      val countryCode: String = "NL"
      val countryName: String = "Netherlands"
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[RegistrationConnector].toInstance(mockRegistrationConnector))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.AlreadyRegisteredOtherCountryController.onPageLoad(countryCode).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[AlreadyRegisteredOtherCountryView]

        status(result) `mustBe` OK
        contentAsString(result) `mustBe` view(countryName, None, None, isReversal = false)(request, messages(application)).toString
      }
    }

    "must return OK and the correct view for a GET when an effective date exists" in {

      when(mockRegistrationConnector.getSavedExternalEntry()(any())) thenReturn Future.successful(Right(ExternalEntryUrl(None)))

      val countryCode: String = "NL"
      val countryName: String = "Netherlands"

      val exclusionEffectiveDate: Option[LocalDate] = Some(LocalDate.now(stubClockAtArbitraryDate).minusDays(1))

      val activeTraderResult = ActiveTraderResult(
        isReversal = false,
        exclusionEffectiveDate = exclusionEffectiveDate
      )

      val answers = emptyUserAnswers.set(ActiveTraderResultQuery, activeTraderResult).success.value

      val application = applicationBuilder(userAnswers = Some(answers))
        .overrides(bind[RegistrationConnector].toInstance(mockRegistrationConnector))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.AlreadyRegisteredOtherCountryController.onPageLoad(countryCode).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[AlreadyRegisteredOtherCountryView]

        val formattedExclusionEffectiveDate: Option[String] = exclusionEffectiveDate.map(_.format(dateFormatter))

        status(result) `mustBe` OK
        contentAsString(result) `mustBe` view(countryName, None, formattedExclusionEffectiveDate, isReversal = false)(request, messages(application)).toString
      }
    }

    "must return OK and the correct view when connector returns Left(error)" in {

      when(mockRegistrationConnector.getSavedExternalEntry()(any())) thenReturn Future.successful(Left("Some error"))

      val countryCode: String = "FR"
      val countryName: String = "France"
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .overrides(bind[RegistrationConnector].toInstance(mockRegistrationConnector))
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.AlreadyRegisteredOtherCountryController.onPageLoad(countryCode).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[AlreadyRegisteredOtherCountryView]

        status(result) `mustBe` OK
        contentAsString(result) `mustBe` view(countryName, None, None, isReversal = false)(request, messages(application)).toString
      }
    }
  }
}
