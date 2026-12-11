package com.cengine.ide.parser

import com.cengine.ide.model.UiNode
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

class XmlScreenParser {

    fun parse(source: String, file: String): UiNode {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(source))
        parser.nextTag()
        return readElement(parser, file)
    }

    private fun readElement(parser: XmlPullParser, file: String): UiNode {
        val tag = parser.name
        val line = parser.lineNumber
        val attributes = buildMap<String, String> {
            repeat(parser.attributeCount) { index ->
                put(parser.getAttributeName(index), parser.getAttributeValue(index))
            }
        }
        val children = mutableListOf<UiNode>()
        val text = StringBuilder()
        while (true) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> children.add(readElement(parser, file))
                XmlPullParser.TEXT -> text.append(parser.text)
                XmlPullParser.END_TAG -> return UiNode(tag, attributes, children, text.toString().trim(), file, line)
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("unexpected end of document", parser, null)
            }
        }
    }
}
