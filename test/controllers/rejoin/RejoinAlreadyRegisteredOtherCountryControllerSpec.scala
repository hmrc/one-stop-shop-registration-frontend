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

package controllers.rejoin

import base.SpecBase
import config.FrontendAppConfig
import formats.Format.dateFormatter
import models.Country.getCountryName
import models.revalidate.ActiveTraderResult
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.ActiveTraderResultQuery
import views.html.rejoin.RejoinAlreadyRegisteredOtherCountryView

import java.time.LocalDate

class RejoinAlreadyRegisteredOtherCountryControllerSpec extends SpecBase {

  private val countryCode: String = arbitraryCountry.arbitrary.sample.value.code
  private val countryName: String = getCountryName(countryCode)

  "RejoinAlreadyRegisteredOtherCountry Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(basicUserAnswersWithVatInfo)).build()

      running(application) {
        val config = application.injector.instanceOf[FrontendAppConfig]

        val request = FakeRequest(GET, routes.RejoinAlreadyRegisteredOtherCountryController.onPageLoad(countryCode).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[RejoinAlreadyRegisteredOtherCountryView]

        status(result) `mustBe` OK
        contentAsString(result) `mustBe` view(config.ossYourAccountUrl, countryName, None, isReversal = false)(request, messages(application)).toString
      }
    }
    
    "must return OK and the correct view for a GET when an exclusion effective date exists" in {

      val exclusionEffectiveDate: Option[LocalDate] = Some(LocalDate.now(stubClockAtArbitraryDate).minusDays(1))

      val activeTraderResult = ActiveTraderResult(
        isReversal = false,
        exclusionEffectiveDate = exclusionEffectiveDate
      )

      val answers = basicUserAnswersWithVatInfo.set(ActiveTraderResultQuery, activeTraderResult).success.value

      val application = applicationBuilder(userAnswers = Some(answers)).build()

      running(application) {
        val config = application.injector.instanceOf[FrontendAppConfig]

        val request = FakeRequest(GET, routes.RejoinAlreadyRegisteredOtherCountryController.onPageLoad(countryCode).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[RejoinAlreadyRegisteredOtherCountryView]

        val formattedExclusionEffectiveDate: Option[String] = exclusionEffectiveDate.map(_.format(dateFormatter))

        status(result) `mustBe` OK
        contentAsString(result) `mustBe` view(config.ossYourAccountUrl, countryName, formattedExclusionEffectiveDate, isReversal = false)(request, messages(application)).toString
      }
    }
  }
}
