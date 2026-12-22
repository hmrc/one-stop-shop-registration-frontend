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

package controllers.previousRegistrations

import controllers.actions.*
import controllers.amend.routes
import formats.Format.dateFormatter
import logging.Logging
import models.revalidate.ActiveTraderResult
import models.{Country, Index, Mode}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import queries.ActiveTraderResultQuery
import queries.previousRegistration.PreviousSchemeForCountryQuery
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.previousRegistrations.SchemeStillActiveView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class SchemeStillActiveController @Inject()(
                                       override val messagesApi: MessagesApi,
                                       cc: AuthenticatedControllerComponents,
                                       view: SchemeStillActiveView
                                     )(implicit executionContext: ExecutionContext) extends FrontendBaseController with I18nSupport with Logging {

  protected val controllerComponents: MessagesControllerComponents = cc

  def onPageLoad(mode: Mode, countryCode: String, countryIndex: Index, schemeIndex: Index): Action[AnyContent] = (cc.authAndGetOptionalData(Some(mode))) {
    implicit request =>

      // TODO - TEST
      val activeTrader: ActiveTraderResult = request.userAnswers.flatMap(_.get(ActiveTraderResultQuery)) match {
        case Some(answers) => answers
        case _ =>
          val errorMessage: String = "No active trader result retrieved"
          val exception: Exception = new Exception(errorMessage)
          logger.error(errorMessage)
          throw exception
      }

      val formattedExclusionEffectiveDate: Option[String] = activeTrader.exclusionEffectiveDate.map(_.format(dateFormatter))


      Ok(view(mode, Country.getCountryName(countryCode), countryIndex, schemeIndex, formattedExclusionEffectiveDate, activeTrader.isReversal))
  }

  def deleteAndRedirect(countryIndex: Index, schemeIndex: Index): Action[AnyContent] = (cc.actionBuilder andThen cc.identify andThen cc.getData).async {
    implicit request =>

      request.userAnswers.map {
        answers =>

          for {
            updatedAnswers <- Future.fromTry(answers.remove(PreviousSchemeForCountryQuery(countryIndex, schemeIndex)))
            _ <- cc.sessionRepository.set(updatedAnswers)
          } yield {
            Redirect(routes.ChangeYourRegistrationController.onPageLoad())
          }
      }.getOrElse(Future.successful(Redirect(routes.AmendJourneyRecoveryController.onPageLoad().url)))
  }

}
