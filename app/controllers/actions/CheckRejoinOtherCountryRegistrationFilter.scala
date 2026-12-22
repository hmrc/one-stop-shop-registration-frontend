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

package controllers.actions

import config.FrontendAppConfig
import controllers.rejoin.routes
import logging.Logging
import models.requests.AuthenticatedDataRequest
import models.{Mode, RejoinLoopMode, RejoinMode}
import play.api.mvc.Results.Redirect
import play.api.mvc.{ActionFilter, Result}
import repositories.AuthenticatedUserAnswersRepository
import services.CoreRegistrationValidationService
import services.revalidate.SetActiveTraderResult
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import utils.FutureSyntax.FutureOps

import java.time.Clock
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class CheckRejoinOtherCountryRegistrationFilterImpl(
                                                     mode: Option[Mode],
                                                     coreRegistrationValidationService: CoreRegistrationValidationService,
                                                     appConfig: FrontendAppConfig,
                                                     clock: Clock,
                                                     sessionRepository: AuthenticatedUserAnswersRepository
                                                   )(implicit val executionContext: ExecutionContext)
  extends ActionFilter[AuthenticatedDataRequest] with SetActiveTraderResult with Logging {

  override protected def filter[A](request: AuthenticatedDataRequest[A]): Future[Option[Result]] = {
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    if (appConfig.otherCountryRegistrationValidationEnabled && Seq(RejoinMode, RejoinLoopMode).exists(mode.contains)) {
      coreRegistrationValidationService.searchUkVrn(request.vrn)(hc, request).flatMap {
        case Some(activeMatch) if activeMatch.isActiveTrader(clock) =>
          // TODO -> TEST & FAKE
          setActiveTraderResultAndRedirect(
            activeMatch = activeMatch,
            sessionRepository = sessionRepository,
            redirect = routes.RejoinAlreadyRegisteredOtherCountryController.onPageLoad(activeMatch.memberState)
          )(request, executionContext).map(Some(_))

        case Some(activeMatch) if activeMatch.isQuarantinedTrader(clock) =>
          Some(Redirect(
            routes.CannotRejoinQuarantinedCountryController.onPageLoad(activeMatch.memberState, activeMatch.getEffectiveDate)
          )).toFuture

        case _ => None.toFuture
      }
    } else {
      None.toFuture
    }
  }
}

class CheckRejoinOtherCountryRegistrationFilter @Inject()(
                                                           coreRegistrationValidationService: CoreRegistrationValidationService,
                                                           appConfig: FrontendAppConfig,
                                                           clock: Clock,
                                                           sessionRepository: AuthenticatedUserAnswersRepository
                                                         )(implicit val executionContext: ExecutionContext) {

  def apply(mode: Option[Mode]): CheckRejoinOtherCountryRegistrationFilterImpl =
    new CheckRejoinOtherCountryRegistrationFilterImpl(mode, coreRegistrationValidationService, appConfig, clock, sessionRepository)
}

